/*
 * Copyright 2023 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.kb2.stashtvapp.presentation.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.ui.graphics.vector.ImageVector
import com.kb2.stashtvapp.presentation.screens.categories.CategorySceneListScreen
import com.kb2.stashtvapp.presentation.screens.performers.PerformerDetailsScreen
import com.kb2.stashtvapp.presentation.screens.studios.StudioDetailsScreen
import com.kb2.stashtvapp.presentation.screens.scenes.SceneDetailsScreen
import com.kb2.stashtvapp.presentation.screens.videoPlayer.VideoPlayerScreen

enum class Screens(
    private val args: List<String>? = null,
    val isTabItem: Boolean = false,
    val tabIcon: ImageVector? = null
) {
    Profile,
    Home(isTabItem = true),
    Studios(isTabItem = true),
    Performers(isTabItem = true),
    Categories(isTabItem = true),
    Scenes(isTabItem = true),
//    Shows(isTabItem = true),
    Favourites(isTabItem = true, tabIcon = Icons.Default.Favorite),
    Search(isTabItem = true, tabIcon = Icons.Default.Search),
    CategorySceneList(listOf(CategorySceneListScreen.CategoryIdBundleKey)),
    StudioDetails(listOf(StudioDetailsScreen.StudioIdBundleKey)),
    PerformerDetails(listOf(PerformerDetailsScreen.PerformerIdBundleKey)),
    SceneDetails(listOf(SceneDetailsScreen.SceneIdBundleKey)),
    Dashboard,
    VideoPlayer(listOf(VideoPlayerScreen.SceneIdBundleKey, VideoPlayerScreen.StartPositionBundleKey));

    operator fun invoke(): String {
        val argList = StringBuilder()
        args?.let { nnArgs ->
            nnArgs.forEach { arg -> argList.append("/{$arg}") }
        }
        return name + argList
    }

    fun withArgs(vararg args: Any): String {
        val destination = StringBuilder()
        args.forEach { arg -> destination.append("/$arg") }
        return name + destination
    }
}
