# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Preserve source/line info for crash reports.
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-renamesourcefileattribute SourceFile

# ---------------------------------------------------------------------------
# Hilt / Dagger
# ---------------------------------------------------------------------------
# Hilt generates _HiltModules, Hilt_* wrappers, and uses reflection for
# component creation + @AndroidEntryPoint injection. Keep the generated code
# plus Dagger's runtime annotations.
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper
-keep,allowobfuscation @interface dagger.hilt.android.AndroidEntryPoint
-keep,allowobfuscation @interface dagger.hilt.android.HiltAndroidApp
-keep,allowobfuscation @interface dagger.hilt.android.lifecycle.HiltViewModel
-keep,allowobfuscation @interface dagger.Module
-keep,allowobfuscation @interface dagger.Provides
-keep,allowobfuscation @interface dagger.Binds
-keep,allowobfuscation @interface dagger.hilt.InstallIn

# Keep classes annotated with Hilt entry-point annotations and their members.
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }
-keep @dagger.Module class * { *; }
-keep @dagger.hilt.InstallIn class * { *; }

# Keep Hilt generated classes (suffix _HiltModules, _Factory, _MembersInjector, Hilt_*).
-keep class **_HiltModules { *; }
-keep class **_HiltModules$* { *; }
-keep class **_Factory { *; }
-keep class **_MembersInjector { *; }
-keep class hilt_aggregated_deps.** { *; }
-keep class dagger.hilt.android.internal.** { *; }
-keep class * extends dagger.hilt.android.internal.lifecycle.HiltViewModelFactory$ViewModelFactoriesEntryPoint
-keep class **Hilt_* { *; }

# @Inject constructors / fields need to survive shrinking.
-keepclasseswithmembers class * {
    @javax.inject.Inject <init>(...);
}
-keepclassmembers class * {
    @javax.inject.Inject <fields>;
    @javax.inject.Inject <methods>;
}

# ---------------------------------------------------------------------------
# Room
# ---------------------------------------------------------------------------
# Room uses reflection on @Database / @Entity / @Dao classes and generates
# *_Impl classes that must not be stripped or renamed.
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Database class * { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class **_Impl { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
    @androidx.room.* <fields>;
}
-dontwarn androidx.room.paging.**

# ---------------------------------------------------------------------------
# kotlinx.serialization
# ---------------------------------------------------------------------------
# Keep the serializer companions and the @Serializable-annotated classes so
# that the generated serializer() lookup keeps working post-R8.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

# Keep `INSTANCE.serializer()` of serializable objects.
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Keep `serializer()` on companion objects of @Serializable classes.
-if @kotlinx.serialization.Serializable class ** {
    static **$Companion Companion;
}
-keepclassmembers class <2>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep `serializer()` on data objects / sealed-hierarchy roots.
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable <init>(...);
}
-keep,includedescriptorclasses class com.happypuppy.simplerandomreminders.**$$serializer { *; }
-keepclassmembers class com.happypuppy.simplerandomreminders.** {
    *** Companion;
}
-keepclasseswithmembers class com.happypuppy.simplerandomreminders.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Suppress kotlinx.serialization internal warnings.
-dontwarn kotlinx.serialization.**
-dontwarn kotlinx.coroutines.**

# ---------------------------------------------------------------------------
# Navigation Compose type-safe routes
# ---------------------------------------------------------------------------
# YappRoute uses kotlinx.serialization for type-safe navigation; the rules
# above cover it, but keep the sealed hierarchy explicitly to be safe.
-keep class com.happypuppy.simplerandomreminders.ui.navigation.YappRoute { *; }
-keep class com.happypuppy.simplerandomreminders.ui.navigation.YappRoute$* { *; }

# ---------------------------------------------------------------------------
# Misc
# ---------------------------------------------------------------------------
# Glance / AppWidget receivers are referenced from the manifest, AGP handles
# them automatically. BroadcastReceivers in this app are also manifest-declared.

# Keep enum values used by Room TypeConverters / reflection-based code paths.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
