package app.redlite;

import android.app.Activity;
import android.content.Intent;
import android.webkit.WebView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class MediaPolicyInstrumentedTest {
    private Activity activity;
    private WebView webView;

    private static final String FIXTURE =
        "<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'></head><body>" +
        "<main class='note-container'><div class='media-container' id='single'>" +
        "<img id='photo' src='data:image/gif;base64,R0lGODlhAQABAAD/ACwAAAAAAQABAAACADs='></div>" +
        "<div class='media-container' id='player'><video id='video' loop></video></div></main>" +
        "</body></html>";

    @Before public void launchAppWithLocalFixture() throws Exception {
        Intent intent = new Intent(InstrumentationRegistry.getInstrumentation().getTargetContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("redlite_test_html", FIXTURE);
        activity = InstrumentationRegistry.getInstrumentation().startActivitySync(intent);
        Field field = MainActivity.class.getDeclaredField("webView");
        field.setAccessible(true);
        webView = (WebView) field.get(activity);
        assertTrue("WebView was not created", webView != null);
        assertTrue("Local HTML fixture did not finish loading",
            waitForJs("document.readyState === 'complete' && document.querySelector('#single img') !== null", "true", 15000));
        // Execute the exact production JavaScript payload against the deterministic local fixture.
        String patchScript = ((MainActivity) activity).buildResponsivePageFixScript();
        evaluateScript(patchScript);
        assertTrue("Responsive patch was not injected; JS error: " +
                evaluate("'called=' + window.__redliteApplyCalled + '; error=' + (window.__redlitePatchError || 'none') + '; readyState=' + document.readyState"),
            waitForJs("!!document.getElementById('redlite-responsive-fixes')", "true", 5000));
    }

    @After public void closeActivity() {
        if (activity != null) InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> activity.finish());
    }

    @Test public void responsiveStylesAreInjectedForSingleMedia() throws Exception {
        String result = evaluate("document.getElementById('redlite-responsive-fixes').textContent.includes('max-height:82vh')");
        assertEquals("true", result);
        assertEquals("true", evaluate("document.querySelector('#single img') !== null"));
    }

    @Test public void existingAndDynamicallyAddedVideosDoNotLoop() throws Exception {
        assertEquals("false", evaluate("document.getElementById('video').hasAttribute('loop')"));
        evaluate("var v=document.createElement('video');v.id='late-video';v.setAttribute('loop','');document.body.appendChild(v);'added'");
        assertTrue("MutationObserver did not remove loop from dynamically inserted video",
            waitForJs("document.getElementById('late-video') && !document.getElementById('late-video').hasAttribute('loop')", "true", 5000));
    }

    private void evaluateScript(String script) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
            webView.evaluateJavascript(script, result -> latch.countDown())
        );
        if (!latch.await(5, TimeUnit.SECONDS)) throw new AssertionError("Patch JavaScript evaluation timed out");
    }

    private boolean waitForJs(String expression, String expected, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            try { if (expected.equals(evaluate(expression))) return true; } catch (Exception ignored) { }
            Thread.sleep(200);
        }
        return false;
    }

    private String evaluate(String expression) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> value = new AtomicReference<>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
            webView.evaluateJavascript(expression, result -> { value.set(result); latch.countDown(); })
        );
        if (!latch.await(5, TimeUnit.SECONDS)) throw new AssertionError("JavaScript evaluation timed out: " + expression);
        return value.get();
    }
}
