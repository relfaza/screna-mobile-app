# Keep Retrofit & Gson DTOs, Knowledge Base models, and Room JSON payloads
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod
-keep class com.example.screna.data.remote.** { *; }
-keep class com.example.screna.domain.model.** { *; }
-keep class com.example.screna.data.repository.ScreeningDraftPayload { *; }
-keep class com.example.screna.domain.engine.ScreeningSubject { *; }
-keep class com.example.screna.domain.engine.SymptomAnswer { *; }

# Keep Gson TypeToken subclasses
-keep class * extends com.google.gson.reflect.TypeToken
-keep public class * implements java.lang.reflect.Type

# Keep Retrofit service interface & methods
-keep interface com.example.screna.data.remote.ScrenaApi { *; }

# Keep WorkManager CoroutineWorker classes instantiated via reflection
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep WebView JavaScript bridge methods for 3D human anatomy viewer
-keepclassmembers class com.example.screna.ui.components.Body3DJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
