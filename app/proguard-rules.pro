# Project-specific R8 rules.

# DaemonMain is launched directly by app_process (not an Android component), so R8 cannot see its entry point.
-keep class com.x200s.smartgov.control.daemon.DaemonMain { *; }
