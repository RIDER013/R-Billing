# Razorpay Checkout uses runtime/reflection access in parts of its SDK.
-keep class com.razorpay.** { *; }

# Room instantiates its generated implementation by class name.
-keep class com.rider.invoxa.data.AppDatabase_Impl { *; }

# Preserve generic signatures and runtime annotations used by Android libraries.
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod
