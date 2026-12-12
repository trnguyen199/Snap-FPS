package com.snapfps;

import java.lang.reflect.Method;

public final class Constants {
    public static final String MOD_ID = "snapfps";
    public static final String MOD_NAME = "SnapFPS";
    public static final String MOD_VERSION = "2.0.0";
    public static final SnapLogger LOG = new SnapLogger(MOD_NAME);

    private Constants() {}

    /**
     * Lightweight logger facade compatible with both SLF4J (1.18-26.1) and Log4j2 (1.16.5).
     */
    public static final class SnapLogger {
        private final Object delegate;
        private final Method infoMethod;
        private final Method debugMethod;
        private final Method warnThrowableMethod;
        private final java.util.logging.Logger julFallback;

        SnapLogger(String name) {
            Object found = null;
            Method infoM = null;
            Method debugM = null;
            Method warnM = null;
            try {
                Class<?> slf4jFactory = Class.forName("org.slf4j.LoggerFactory");
                found = slf4jFactory.getMethod("getLogger", String.class).invoke(null, name);
                Class<?> loggerCls = Class.forName("org.slf4j.Logger");
                infoM = loggerCls.getMethod("info", String.class, Object[].class);
                debugM = loggerCls.getMethod("debug", String.class, Object[].class);
                warnM = loggerCls.getMethod("warn", String.class, Throwable.class);
            } catch (Throwable ignored) {
                try {
                    Class<?> log4jManager = Class.forName("org.apache.logging.log4j.LogManager");
                    found = log4jManager.getMethod("getLogger", String.class).invoke(null, name);
                    Class<?> loggerCls = Class.forName("org.apache.logging.log4j.Logger");
                    infoM = loggerCls.getMethod("info", String.class, Object[].class);
                    debugM = loggerCls.getMethod("debug", String.class, Object[].class);
                    warnM = loggerCls.getMethod("warn", String.class, Throwable.class);
                } catch (Throwable ignored2) {
                    found = null;
                }
            }
            this.delegate = found;
            this.infoMethod = infoM;
            this.debugMethod = debugM;
            this.warnThrowableMethod = warnM;
            this.julFallback = found == null ? java.util.logging.Logger.getLogger(name) : null;
        }

        public void info(String format, Object... args) {
            if (delegate != null && infoMethod != null) {
                try {
                    infoMethod.invoke(delegate, format, args);
                    return;
                } catch (Throwable ignored) {
                }
            }
            if (julFallback != null) {
                julFallback.info(formatBraces(format, args));
            }
        }

        public void debug(String format, Object... args) {
            if (delegate != null && debugMethod != null) {
                try {
                    debugMethod.invoke(delegate, format, args);
                    return;
                } catch (Throwable ignored) {
                }
            }
            if (julFallback != null) {
                julFallback.fine(formatBraces(format, args));
            }
        }

        public void warn(String message, Throwable error) {
            if (delegate != null && warnThrowableMethod != null) {
                try {
                    warnThrowableMethod.invoke(delegate, message, error);
                    return;
                } catch (Throwable ignored) {
                }
            }
            if (julFallback != null) {
                julFallback.log(java.util.logging.Level.WARNING, message, error);
            }
        }

        private static String formatBraces(String fmt, Object... args) {
            if (args == null || args.length == 0 || fmt == null) {
                return String.valueOf(fmt);
            }
            StringBuilder sb = new StringBuilder(fmt.length() + 32);
            int idx = 0;
            int arg = 0;
            while (idx < fmt.length()) {
                int next = fmt.indexOf("{}", idx);
                if (next < 0 || arg >= args.length) {
                    sb.append(fmt, idx, fmt.length());
                    break;
                }
                sb.append(fmt, idx, next).append(args[arg++]);
                idx = next + 2;
            }
            return sb.toString();
        }
    }
}
