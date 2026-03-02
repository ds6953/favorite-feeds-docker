package com.example.favoritefeeds

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "FavoriteFeedsPrefs")

class FavoriteFeedsPreferences(private val context: Context) {

    suspend fun addToFeedPrefs(feed: FeedData) {
        context.dataStore.edit { prefs ->
            prefs[stringPreferencesKey(feed.tag)] = feed.path
        }
    }

    suspend fun removeFromFeedPrefs(feed: FeedData) {
        context.dataStore.edit { prefs ->
            prefs.remove(stringPreferencesKey(feed.tag))
        }
    }

    suspend fun getAllFeedPrefs(): List<FeedData> {
        val prefs = context.dataStore.data.first()
        return prefs.asMap().map { (key, value) ->
            FeedData(tag = key.name, path = value as String)
        }
    }

    suspend fun clearAllFeedPrefs() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
