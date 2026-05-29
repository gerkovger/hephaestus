package com.gerkovger.hephaestus.deboild.log;

import java.io.PrintWriter;
import java.io.StringWriter;

public enum HephLogger {

    INSTANCE;

    public static enum LogLevel {
        DEBUG(0),
        INFO(10),
        WARN(20),
        ERROR(30);

        public final int value;

        LogLevel(int value) {
            this.value = value;
        }
    }

    private LogLevel minLogLevel = LogLevel.INFO;

    public void setLogLevel(LogLevel logLevel) {
        this.minLogLevel = logLevel;
    }

    public void info(String logMsg, Object... params) {
        printLog(LogLevel.INFO, logMsg, params);
    }

    public void warn(String logMsg, Object... params) {
        printLog(LogLevel.WARN, logMsg, params);
    }

    public void error(String logMsg, Object... params) {
        printLog(LogLevel.ERROR, logMsg, params);
    }

    private void printLog(LogLevel level, String logMsg, Object... params) {
        if (level.value < minLogLevel.value) return;
        var extracted = extract(logMsg, params);
        System.out.println("[" + level + "] " + extracted);
    }

    private static String extract(String logMsg, Object[] params) {
        int idx = 0;
        int paramsIdx = 0;
        int l = logMsg.length();
        int nParams = params.length;
        var extracted = new StringBuffer();
        while (idx < l) {
            if (paramsIdx < nParams && logMsg.charAt(idx) == '{' && idx < l - 1 && logMsg.charAt(idx + 1) == '}') {
                var param = params[paramsIdx++];
                extracted.append(param instanceof Throwable th ? throwableToString(th) : param);
                idx += 2;
            } else {
                extracted.append(logMsg.charAt(idx++));
            }
        }
        return extracted.toString();
    }

    private static String throwableToString(Throwable th) {
        var sw = new StringWriter();
        var pw = new PrintWriter(sw);
        th.printStackTrace(pw);
        return sw.toString();
    }

}

