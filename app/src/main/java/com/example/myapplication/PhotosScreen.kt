package com.example.myapplication

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

private const val COLUMNS = 2
private const val PRELOAD_DISTANCE = 4

@Composable
fun PhotosScreen(
    state: UiState,
    onLoadMore: () -> Unit,
    onHide: (Int) -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        // Стартовая загрузка
        state.items.isEmpty() && state.isLoading -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        // Ошибка при стартовой загрузке
        state.items.isEmpty() && state.isError && !state.canRestore -> {
            Column(
                modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.error_text))
                Button(onClick = onLoadMore, modifier = Modifier.padding(top = 8.dp)) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
        else -> PhotosContent(state, onLoadMore, onHide, onRestore, modifier)
    }
}

@Composable
private fun PhotosContent(
    state: UiState,
    onLoadMore: () -> Unit,
    onHide: (Int) -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize()) {
        Button(
            onClick = onRestore,
            enabled = state.canRestore,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(stringResource(R.string.restore))
        }
        PhotosGrid(
            state = state,
            onLoadMore = onLoadMore,
            onHide = onHide,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PhotosGrid(
    state: UiState,
    onLoadMore: () -> Unit,
    onHide: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gridState = rememberLazyStaggeredGridState()

    // Дошли почти до конца списка
    val nearEnd by remember {
        derivedStateOf {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= info.totalItemsCount - PRELOAD_DISTANCE
        }
    }
    LaunchedEffect(nearEnd, state.items.size, state.isLoading) {
        if (nearEnd && !state.isError) onLoadMore()
    }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(COLUMNS),
        state = gridState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalItemSpacing = 8.dp
    ) {
        itemsIndexed(state.items) { index, photo ->
            val number = index + 1
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { showPhotoNotification(context, number) },
                        onLongClick = { onHide(index) }
                    )
            ) {
                AsyncImage(
                    model = photo.url,
                    contentDescription = stringResource(R.string.image_description, number),
                    contentScale = ContentScale.Crop,
                    // Сохраняем пропорции исходной картинки
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(photo.width.toFloat() / photo.height)
                )
            }
        }

        // Плашка внизу списка: загрузка или ошибка
        if (state.isLoading || state.isError) {
            item(span = StaggeredGridItemSpan.FullLine) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    if (state.isLoading) {
                        CircularProgressIndicator()
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.error_text))
                            Button(onClick = onLoadMore) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                }
            }
        }
    }
}
