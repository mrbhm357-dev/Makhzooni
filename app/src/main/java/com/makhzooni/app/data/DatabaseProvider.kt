package com.makhzooni.app.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private val MIGRATION_1_2 = object : Migration(1, 2) {

    override fun migrate(database: SupportSQLiteDatabase) {

        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS batches_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                productId INTEGER NOT NULL,
                batchNumber TEXT NOT NULL,
                quantity INTEGER NOT NULL,
                productionDate INTEGER,
                expiryDate INTEGER NOT NULL,
                purchasePrice REAL NOT NULL,
                salePrice REAL NOT NULL,
                supplierName TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                FOREIGN KEY(productId)
                    REFERENCES products(id)
                    ON UPDATE NO ACTION
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )

        database.execSQL(
            """
            INSERT INTO batches_new (
                id, productId, batchNumber, quantity,
                productionDate, expiryDate, purchasePrice,
                salePrice, supplierName, createdAt
            )
            SELECT
                id, productId, batchNumber, quantity,
                productionDate, expiryDate, purchasePrice,
                salePrice, supplierName, createdAt
            FROM batches
            WHERE productId IN (SELECT id FROM products)
            """.trimIndent()
        )

        database.execSQL("DROP TABLE batches")

        database.execSQL("ALTER TABLE batches_new RENAME TO batches")

        database.execSQL(
            "CREATE INDEX IF NOT EXISTS index_batches_productId ON batches(productId)"
        )
    }
}

object DatabaseProvider {

    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "makhzooni_database"
            )
                .addMigrations(MIGRATION_1_2)
                .build()

            INSTANCE = instance
            instance
        }
    }
}
