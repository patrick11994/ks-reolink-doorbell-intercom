// SPDX-License-Identifier: Apache-2.0
package io.github.patrick11994.reolinkdoorbell;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

/**
 * The Doorbell view's body: an empty frame that holds a call screen while the view shows. Apart from the plugin, so
 * the plugin's class loads on the JVM in tests, without Android's view classes.
 */
final class ViewBody {
    private ViewBody() {}

    static View create(Context context) {
        return new FrameLayout(context);
    }

    /** On the main thread: the call screen fills the body. */
    static void show(View body, DoorbellView screen) {
        ((FrameLayout) body).addView(screen, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    /** On the main thread: empties the body, and its surface goes with it; true when screen was in it. */
    static boolean clear(View body, DoorbellView screen) {
        FrameLayout frame = (FrameLayout) body;
        boolean held = false;
        for (int i = 0; i < frame.getChildCount(); i++) held |= frame.getChildAt(i) == screen;
        frame.removeAllViews();
        return held;
    }
}
