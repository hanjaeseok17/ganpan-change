# R8 rules for the release build (D24).
# ML Kit / Firebase components are created by reflection from the manifest: keep their no-arg constructors,
# otherwise text recognition and translation fail only in release (NoSuchMethodException in ComponentDiscovery).
-keep class * implements com.google.firebase.components.ComponentRegistrar { public <init>(); }
