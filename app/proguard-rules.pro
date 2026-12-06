-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses
# Firestore POJO mapping reflection ব্যবহার করে
-keep class com.example.remindernotes.data.Reminder { *; }
-dontwarn kotlinx.coroutines.**
