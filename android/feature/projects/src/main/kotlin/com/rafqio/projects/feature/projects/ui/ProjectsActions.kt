package com.rafqio.projects.feature.projects.ui

internal class ProjectsActions(
    val onSearch: (String) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onOpen: (String) -> Unit = {},
    /** Null when this person's role doesn't create projects. */
    val onNew: (() -> Unit)? = null,
)
