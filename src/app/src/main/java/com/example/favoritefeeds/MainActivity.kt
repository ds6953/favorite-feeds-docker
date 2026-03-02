package com.example.favoritefeeds

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.favoritefeeds.ui.theme.FavoritefeedsTheme
import kotlinx.coroutines.launch

// --- MainActivity ---
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FavoritefeedsTheme {
                Feeds()
            }
        }
    }
}

// --- Data Class ---
data class FeedData(val path: String = "", val tag: String = "")

// Color constant used for the feed list background
val lightOrange = Color(0xFFFFE0B2)

// --- Feeds Composable (main screen) ---
@Composable
fun Feeds() {

    var feedPathState by remember {
        mutableStateOf(value = "")
    }

    var tagState by remember {
        mutableStateOf(value = "")
    }

    // States for tracking editing
    var oldFeedPath by remember { mutableStateOf("") }
    var oldTag by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }

    var listItems = remember {
        mutableStateListOf(
            FeedData(path = "cnn_tech.rss", tag = "Tech"),
            FeedData(path = "cnn_topstories.rss", tag = "Top"),
            FeedData(path = "cnn_world.rss", tag = "World"),
        )
    }

    val context = LocalContext.current
    val prefs = FavoriteFeedsPreferences(context)
    val scope = rememberCoroutineScope()

    // Load saved feeds from DataStore on startup
    LaunchedEffect(Unit) {
        val savedFeeds = prefs.getAllFeedPrefs()
        if (savedFeeds.isNotEmpty()) {
            listItems.clear()
            listItems.addAll(savedFeeds)
        }
        listItems.sortWith(
            comparator = compareBy(
                comparator = String.CASE_INSENSITIVE_ORDER,
                selector = { it.tag }
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(all = 10.dp)
    ) {
        // Feed Path text field
        TextField(
            value = feedPathState,
            onValueChange = { feedPathState = it },
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp
            ),
            label = { Text("Feed Path") },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(height = 8.dp))

        // Tag row with tag input + Save button
        TagRow(
            tag = tagState,
            updateTag = { newTag -> tagState = newTag },
            feedPath = feedPathState,
            updateFeedPath = { newPath -> feedPathState = newPath },
            listItems = listItems,
            prefs = prefs,
            isEditing = isEditing,
            updateIsEditing = { isEditing = it },
            oldFeedPath = oldFeedPath,
            updateOldFeedPath = { oldFeedPath = it },
            oldTag = oldTag,
            updateOldTag = { oldTag = it }
        )

        Spacer(modifier = Modifier.height(height = 8.dp))

        // Feed list area
        Column(
            modifier = Modifier.weight(weight = 1f),
        ) {
            Box(
                modifier = Modifier
                    .background(color = lightOrange)
                    .padding(all = 8.dp)
                    .fillMaxSize()
            ) {
                FeedsRow(
                    listItems = listItems,
                    updateFeedPath = { newPath -> feedPathState = newPath },
                    updateTag = { newTag -> tagState = newTag },
                    updateIsEditing = { isEditing = it },
                    updateOldFeedPath = { oldFeedPath = it },
                    updateOldTag = { oldTag = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(height = 8.dp))

        // Clear Tags button with confirmation dialog
        Button(
            onClick = {
                val builder = AlertDialog.Builder(context)
                builder.setTitle(R.string.confirmTitle)
                builder.setMessage(R.string.confirmMessage)
                builder.setPositiveButton(R.string.erase) { _, _ ->
                    listItems.clear()
                    feedPathState = ""
                    tagState = ""
                    scope.launch {
                        prefs.clearAllFeedPrefs()
                    }
                }
                builder.setNegativeButton(R.string.cancel, null)
                builder.create().show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Clear Tags")
        }
    }
}

// --- FeedsRow Composable ---
@Composable
fun FeedsRow(
    updateFeedPath: (String) -> Unit,
    updateTag: (String) -> Unit,
    listItems: SnapshotStateList<FeedData>,
    updateIsEditing: (Boolean) -> Unit,
    updateOldFeedPath: (String) -> Unit,
    updateOldTag: (String) -> Unit
) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState
    ) {
        itemsIndexed(
            items = listItems,
            key = { _, listItem -> listItem.tag }
        ) { index, item ->
            FeedItemRow(
                feedItem = item,
                updateFeedPath = updateFeedPath,
                updateTag = updateTag,
                updateIsEditing = updateIsEditing,
                updateOldFeedPath = updateOldFeedPath,
                updateOldTag = updateOldTag
            )
            if (index < listItems.lastIndex) {
                Spacer(modifier = Modifier.height(4.dp))
            }
        }//itemsIndexed

        item {
            if (listItems.count() == 0) {
                //could be another composable
                Text(
                    text = "No Feeds to Display",
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }//if count == 0
        }//item
    }//LazyColumn
}//FeedsRow

// --- FeedItemRow Composable ---
@Composable
fun FeedItemRow(
    feedItem: FeedData,
    updateFeedPath: (String) -> Unit,
    updateTag: (String) -> Unit,
    updateIsEditing: (Boolean) -> Unit,
    updateOldFeedPath: (String) -> Unit,
    updateOldTag: (String) -> Unit
) {
    val context = LocalContext.current
    val baseURL = stringResource(id = R.string.searchURL)

    Row(
        modifier = Modifier
            .height(IntrinsicSize.Max)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Main button — opens the RSS feed URL in a browser
        Button(
            modifier = Modifier.weight(weight = 1f), //so it takes all available space
            onClick = {
                //create the URL
                val urlString = baseURL + feedItem.path

                //create an intent to launch a web browser
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(urlString)
                )

                //start the intent
                context.startActivity(webIntent)
            },
            shape = RoundedCornerShape(size = 4.dp)
        ) {
            Text(
                text = feedItem.tag,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxHeight()
                    .wrapContentHeight(Alignment.CenterVertically)
            )
        }//Button

        Spacer(modifier = Modifier.width(width = 8.dp))

        // Edit button — populates text fields with this item's data
        // and stores old values for proper editing
        Button(
            onClick = {
                updateFeedPath(feedItem.path)
                updateTag(feedItem.tag)
                updateIsEditing(true)
                updateOldFeedPath(feedItem.path)
                updateOldTag(feedItem.tag)
            },
            shape = RoundedCornerShape(size = 4.dp)
        ) {
            BasicText(
                text = stringResource(id = R.string.edit),
                modifier = Modifier
                    .fillMaxHeight()
                    .wrapContentHeight(Alignment.CenterVertically),
                style = TextStyle(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                ),
                maxLines = 1
            )
        }//Button
    }//Row
}//FeedItemRow

// --- TagRow Composable ---
@Composable
fun TagRow(
    tag: String,
    updateTag: (String) -> Unit,
    feedPath: String,
    updateFeedPath: (String) -> Unit,
    listItems: SnapshotStateList<FeedData>,
    prefs: FavoriteFeedsPreferences,
    isEditing: Boolean,
    updateIsEditing: (Boolean) -> Unit,
    oldFeedPath: String,
    updateOldFeedPath: (String) -> Unit,
    oldTag: String,
    updateOldTag: (String) -> Unit
) {

    val context = LocalContext.current //needed for dialog box
    val focusManager = LocalFocusManager.current //needed for dismissing the keyboard
    val scope = rememberCoroutineScope()

    //use IntrinsicSize so we can center text on the button below
    //using fillMaxSize/Width/Height on children
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Max)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tag text field
        TextField(
            value = tag,
            onValueChange = { updateTag(it) },
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp
            ),
            label = { Text("Feed Tag") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(width = 8.dp))

        // Save Button
        Button(
            onClick = {
                if (tag.isNotBlank() && feedPath.isNotBlank()) {
                    if (isEditing) {
                        // Remove the existing entry from the list
                        listItems.removeIf { it.tag == oldTag && it.path == oldFeedPath }

                        // Remove from DataStore, then reset old values
                        // Don't reset old values until you come back from removing from preferences
                        scope.launch {
                            prefs.removeFromFeedPrefs(FeedData(path = oldFeedPath, tag = oldTag))
                            // Only reset old values after DataStore remove completes
                            updateOldFeedPath("")
                            updateOldTag("")
                            updateIsEditing(false)
                        }
                    }

                    // Add new entry to the list
                    listItems.add(FeedData(path = feedPath, tag = tag))

                    // Add to DataStore
                    scope.launch {
                        prefs.addToFeedPrefs(FeedData(path = feedPath, tag = tag))
                    }

                    // Sort after adding/saving
                    listItems.sortWith(
                        comparator = compareBy(
                            comparator = String.CASE_INSENSITIVE_ORDER,
                            selector = { it.tag }
                        )
                    )

                    Log.d("BDF", listItems.joinToString())

                    updateTag("")
                    updateFeedPath("")
                    focusManager.clearFocus() //dismiss the keyboard
                } else {
                    //display error dialog
                    val builder = AlertDialog.Builder(context)
                    builder.setTitle(R.string.missingTitle)
                    builder.setPositiveButton(R.string.OK, null)
                    builder.setMessage(R.string.missingMessage)

                    val errorDialog: AlertDialog = builder.create()
                    errorDialog.show()
                }//else
            },
            shape = RoundedCornerShape(size = 4.dp)
        ) {
            BasicText(
                text = stringResource(id = R.string.save),
                style = TextStyle(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                ),
                modifier = Modifier
                    .fillMaxHeight()
                    .wrapContentHeight(Alignment.CenterVertically)
            )
        }//Button
    }//Row
}//TagRow

// --- Preview ---
@Composable
fun FeedsPreview() {
    FavoritefeedsTheme {
        Feeds()
    }
}
