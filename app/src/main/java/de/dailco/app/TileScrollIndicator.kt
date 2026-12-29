package de.dailco.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

/** Same independent-list position indicator for mail and news. */
@Composable
internal fun BoxScope.TileScrollIndicator(state:LazyListState) {
    val thumb=MaterialTheme.colorScheme.primary
    val track=MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.matchParentSize()){
        if(state.canScrollForward||state.canScrollBackward){
            val info=state.layoutInfo
            val count=info.totalItemsCount
            if(count>0&&size.height>0f){
                val barWidth=3.dp.toPx()
                val h=size.height
                val visible=info.visibleItemsInfo.size.coerceAtLeast(1)
                val thumbHeight=(h*visible/count).coerceIn(minOf(24.dp.toPx(),h),h)
                val maxFirst=(count-visible).coerceAtLeast(1)
                val fraction=when{
                    !state.canScrollBackward->0f
                    !state.canScrollForward->1f
                    else->(state.firstVisibleItemIndex.toFloat()/maxFirst).coerceIn(0f,1f)
                }
                val x=size.width-barWidth
                drawRoundRect(track,Offset(x,0f),Size(barWidth,h),CornerRadius(barWidth/2))
                drawRoundRect(thumb,Offset(x,(h-thumbHeight)*fraction),Size(barWidth,thumbHeight),CornerRadius(barWidth/2))
            }
        }
    }
}
