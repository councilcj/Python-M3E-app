# SDL's native code finds these Java classes and methods by NAME (JNI), so R8 must not rename or remove them.
-keep class org.libsdl.app.** { *; }
-keepclassmembers class * extends org.libsdl.app.SDLActivity { *; }
-dontwarn org.libsdl.app.**

# pymain.c calls GameActivity.runPython() by name.
-keep class com.councilcj.pygamespike.GameActivity { *; }
-keep class com.councilcj.pygamespike.GameActivity$Companion { *; }

# Chaquopy's Java API.
-keep class com.chaquo.python.** { *; }
-dontwarn com.chaquo.python.**

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
