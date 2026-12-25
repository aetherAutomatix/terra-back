package com.terralegacy.game

import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File

/**
 * Mise à jour OTA : compare la version installée avec le manifeste update.json
 * publié à côté du code, télécharge le nouvel APK et propose l'installation.
 */
object UpdateChecker {
    const val UPDATE_JSON_URL =
        "https://raw.githubusercontent.com/aetherAutomatix/terra-back/main/update.json"

    data class Manifest(val versionCode: Int, val versionName: String, val url: String)

    fun check(activity: Activity, manual: Boolean = false) {
        Thread {
            try {
                val conn = java.net.URL(UPDATE_JSON_URL).openConnection()
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                val text = conn.getInputStream().bufferedReader().readText()
                val json = JSONObject(text)
                val manifest = Manifest(
                    json.getInt("versionCode"),
                    json.getString("versionName"),
                    json.getString("url"),
                )
                val current = activity.packageManager
                    .getPackageInfo(activity.packageName, 0).longVersionCode.toInt()
                activity.runOnUiThread {
                    if (manifest.versionCode > current) {
                        showUpdateDialog(activity, manifest)
                    } else if (manual) {
                        Toast.makeText(activity, "Déjà à jour (v$current)", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                if (manual) {
                    activity.runOnUiThread {
                        Toast.makeText(activity, "Vérification impossible (hors ligne ?)", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }.start()
    }

    private fun showUpdateDialog(activity: Activity, manifest: Manifest) {
        AlertDialog.Builder(activity)
            .setTitle("Mise à jour disponible : v${manifest.versionName}")
            .setMessage("Une nouvelle version du jeu est disponible. La télécharger et l'installer maintenant ?")
            .setPositiveButton("Télécharger") { _, _ -> downloadAndInstall(activity, manifest) }
            .setNegativeButton("Plus tard", null)
            .show()
    }

    private fun downloadAndInstall(activity: Activity, manifest: Manifest) {
        Toast.makeText(activity, "Téléchargement de v${manifest.versionName}…", Toast.LENGTH_SHORT).show()
        val file = File(activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "terra-battle-update.apk")
        if (file.exists()) file.delete()
        val request = DownloadManager.Request(Uri.parse(manifest.url))
            .setTitle("Terra Battle Local v${manifest.versionName}")
            .setDestinationUri(Uri.fromFile(file))
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        val dm = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = dm.enqueue(request)

        Thread {
            var done = false
            while (!done) {
                val query = DownloadManager.Query().setFilterById(id)
                dm.query(query).use { cursor ->
                    if (cursor.moveToFirst()) {
                        val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        if (status == DownloadManager.STATUS_SUCCESSFUL || status == DownloadManager.STATUS_FAILED) done = true
                    }
                }
                if (!done) Thread.sleep(500)
            }
            activity.runOnUiThread {
                if (file.exists() && file.length() > 0) installApk(activity, file)
                else Toast.makeText(activity, "Échec du téléchargement", Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun installApk(activity: Activity, file: File) {
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(intent)
    }
}
