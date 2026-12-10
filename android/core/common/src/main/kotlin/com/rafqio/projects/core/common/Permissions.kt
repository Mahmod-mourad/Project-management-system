package com.rafqio.projects.core.common

/**
 * What the app offers each role, in one place. It only hides buttons: the
 * server checks every one of these again.
 */
private val projectManagers = setOf("admin", "manager")

val Session.canManageProjects: Boolean get() = role in projectManagers
