package com.rafqio.projects.feature.projects.ui

internal class ProjectsActions(
    val onSearch: (String) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onOpen: (String) -> Unit = {},
)
