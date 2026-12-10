package com.rafqio.projects.core.network

/**
 * Marks a Retrofit call that never carries the session's token, and whose
 * 401 is that call's own answer, not the end of the session: login (a wrong
 * password is a 401) and register.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Unauthenticated
