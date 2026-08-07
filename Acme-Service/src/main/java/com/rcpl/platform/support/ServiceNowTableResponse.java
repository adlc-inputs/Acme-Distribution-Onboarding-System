package com.rcpl.platform.support;

/** ServiceNow's Table API wraps every response in a top-level {@code "result"} key. */
public record ServiceNowTableResponse<T>(T result) {
}
