package com.example.ui.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex

/**
 * Reusable vertical drag-to-reorder controller for LazyColumn favorite lists on Phone & Tablet.
 * Dragging is initiated directly on the dedicated DragHandle so normal scrolling is never blocked.
 */
@Stable
class DragReorderController(
    private val listState: LazyListState,
    private val haptic: HapticFeedback,
    private val getOnMove: () -> (fromId: String, toId: String) -> Unit,
) {
    var draggedItemId by mutableStateOf<String?>(null)
        private set

    var dragOffsetY by mutableFloatStateOf(0f)
        private set

    fun onDragStart(itemId: String) {
        draggedItemId = itemId
        dragOffsetY = 0f
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun onDrag(deltaY: Float) {
        val activeId = draggedItemId ?: return
        dragOffsetY += deltaY

        val visibleItems = listState.layoutInfo.visibleItemsInfo
        val currentInfo = visibleItems.firstOrNull { it.key == activeId } ?: return
        val currentIndexInVisible = visibleItems.indexOf(currentInfo)
        val draggedCenter = currentInfo.offset + (currentInfo.size / 2f) + dragOffsetY

        if (dragOffsetY > 0f && currentIndexInVisible < visibleItems.lastIndex) {
            val nextInfo = visibleItems[currentIndexInVisible + 1]
            val nextCenter = nextInfo.offset + (nextInfo.size / 2f)
            if (draggedCenter > nextCenter) {
                val targetId = nextInfo.key as? String ?: return
                val offsetShift = (nextInfo.offset - currentInfo.offset).toFloat()
                getOnMove().invoke(activeId, targetId)
                dragOffsetY -= offsetShift
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } else if (dragOffsetY < 0f && currentIndexInVisible > 0) {
            val prevInfo = visibleItems[currentIndexInVisible - 1]
            val prevCenter = prevInfo.offset + (prevInfo.size / 2f)
            if (draggedCenter < prevCenter) {
                val targetId = prevInfo.key as? String ?: return
                val offsetShift = (currentInfo.offset - prevInfo.offset).toFloat()
                getOnMove().invoke(activeId, targetId)
                dragOffsetY += offsetShift
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    fun onDragEnd() {
        draggedItemId = null
        dragOffsetY = 0f
    }

    fun isDragging(itemId: String): Boolean = draggedItemId == itemId
}

@Composable
fun rememberDragReorderController(
    listState: LazyListState,
    onMove: (fromId: String, toId: String) -> Unit,
): DragReorderController {
    val haptic = LocalHapticFeedback.current
    val currentOnMove by rememberUpdatedState(onMove)
    return remember(listState, haptic) {
        DragReorderController(
            listState = listState,
            haptic = haptic,
            getOnMove = { currentOnMove },
        )
    }
}

fun Modifier.dragReorderItem(
    controller: DragReorderController,
    itemId: String,
): Modifier {
    val isDragging = controller.isDragging(itemId)
    return this
        .zIndex(if (isDragging) 2f else 0f)
        .graphicsLayer {
            translationY = if (isDragging) controller.dragOffsetY else 0f
            scaleX = if (isDragging) 1.02f else 1f
            scaleY = if (isDragging) 1.02f else 1f
            shadowElevation = if (isDragging) 16f else 0f
        }
}

fun Modifier.dragReorderHandle(
    controller: DragReorderController,
    itemId: String,
): Modifier {
    return this.pointerInput(controller, itemId) {
        detectDragGestures(
            onDragStart = { controller.onDragStart(itemId) },
            onDragEnd = { controller.onDragEnd() },
            onDragCancel = { controller.onDragEnd() },
            onDrag = { change, dragAmount ->
                change.consume()
                controller.onDrag(dragAmount.y)
            },
        )
    }
}
