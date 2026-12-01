/*
 * Copyright (C) 2024 Block, Inc.
 * Copyright (C) 2026 Project Kousaka
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package okhttp3.internal.platform;

import android.content.Context;
import android.os.Build;
import okhttp3.internal.platform.android.AndroidLog;

/** OkHttp 5 Android platform selection with a pre-API-21 compatibility path. */
public final class PlatformRegistry {
    public static final PlatformRegistry INSTANCE = new PlatformRegistry();

    private PlatformRegistry() {}

    public final Platform findPlatform() {
        AndroidLog.INSTANCE.enable();
        // OkHttp 5's Android adapter targets API 21+. Keep the common socket and
        // TLS implementation on ICS rather than crashing during class init.
        if (Build.VERSION.SDK_INT < 21) {
            return new Platform();
        }
        Platform platform = Android10Platform.Companion.buildIfSupported();
        if (platform != null) return platform;
        platform = AndroidPlatform.Companion.buildIfSupported();
        return platform != null ? platform : new Platform();
    }

    public final boolean isAndroid() {
        return true;
    }

    public final Context getApplicationContext() {
        Platform platform = Platform.get();
        return platform instanceof ContextAwarePlatform
                ? ((ContextAwarePlatform) platform).getApplicationContext() : null;
    }

    public final void setApplicationContext(Context context) {
        Platform platform = Platform.get();
        if (platform instanceof ContextAwarePlatform) {
            ((ContextAwarePlatform) platform).setApplicationContext(context);
        }
    }
}
