package com.example.idem.ui.week

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.idem.ui.components.LabelManagerDialog

/** Week categories use the shared label manager. */
@Composable
fun WeekCategoryDialog(vm: WeekViewModel) {
    val categories by vm.weekCategories.collectAsState()
    LabelManagerDialog(
        title = "Manage Categories",
        subtitle = "Add, rename, recolor or delete week categories.",
        labels = categories,
        addPlaceholder = "New category name",
        onAdd = vm::addCategory,
        onRename = vm::renameCategory,
        onColor = vm::setCategoryColor,
        onDelete = vm::deleteCategory,
        onClose = vm::closeCategoryManager,
    )
}
