# ---------------------------------------------------------------------------
# 当前 release 是 isMinifyEnabled = false（未开启 R8/混淆），这些规则是提前兜底：
# 一旦以后打开混淆，Google API / GMS 的反射解析、OkHttp/JSON 的字段访问不会被裁掉。
# ---------------------------------------------------------------------------

# Google Play services / AuthorizationClient / Drive REST
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**
-keep class com.google.api.** { *; }
-dontwarn com.google.api.**

# JSON 解析（Drive 返回体、本地备份文件）
-keep class org.json.** { *; }

# 网络层
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-keep class okio.** { *; }
-dontwarn okio.**

# 保留泛型签名与注解，反射/序列化相关代码依赖它们
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod
