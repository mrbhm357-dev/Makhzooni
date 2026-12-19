package com.makhzooni.app.data

import android.content.Context

/**

* موفر موحد لقاعدة بيانات مخزوني.

* يعتمد على AppDatabase لمنع إنشاء أكثر من نسخة

* مستقلة من قاعدة البيانات.
  */
  object DatabaseProvider {
  
  fun getDatabase(context: Context): AppDatabase {
  return AppDatabase.getDatabase(context)
  }
  
  fun closeDatabase() {
  AppDatabase.closeDatabase()
  }
  }
