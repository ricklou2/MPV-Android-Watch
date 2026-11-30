package com.ricklou.mpv.watch.di

import com.ricklou.mpv.watch.database.MpvExDatabase
import com.ricklou.mpv.watch.preferences.AdvancedPreferences
import com.ricklou.mpv.watch.preferences.AppearancePreferences
import com.ricklou.mpv.watch.preferences.AudioPreferences
import com.ricklou.mpv.watch.preferences.EqualizerPreferences
import com.ricklou.mpv.watch.preferences.BrowserPreferences
import com.ricklou.mpv.watch.preferences.DecoderPreferences
import com.ricklou.mpv.watch.preferences.FoldersPreferences
import com.ricklou.mpv.watch.preferences.GesturePreferences
import com.ricklou.mpv.watch.preferences.PlayerPreferences
import com.ricklou.mpv.watch.preferences.SettingsManager
import com.ricklou.mpv.watch.preferences.SubtitlesPreferences
import com.ricklou.mpv.watch.preferences.preference.AndroidPreferenceStore
import com.ricklou.mpv.watch.preferences.preference.PreferenceStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val PreferencesModule =
  module {
    single { AndroidPreferenceStore(androidContext()) }.bind(PreferenceStore::class)

    single { AppearancePreferences(get()) }
    singleOf(::PlayerPreferences)
    singleOf(::GesturePreferences)
    singleOf(::DecoderPreferences)
    singleOf(::SubtitlesPreferences)
    singleOf(::AudioPreferences)
    singleOf(::EqualizerPreferences)
    singleOf(::AdvancedPreferences)
    single { BrowserPreferences(get(), androidContext()) }
    singleOf(::FoldersPreferences)
    singleOf(::SettingsManager)
  }
