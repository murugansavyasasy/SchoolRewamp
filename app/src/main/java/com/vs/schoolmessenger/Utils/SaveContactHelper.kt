package com.vs.schoolmessenger.Utils

import com.vs.schoolmessenger.Utils.AppColors

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import com.vs.schoolmessenger.CommonScreens.GlobalVariableData
import com.vs.schoolmessenger.R
import java.io.ByteArrayOutputStream

// Shared by the school and parent dashboards: asks the user to save the school's
// numbers (v_card_numbers from global variables) until all of them are in their contacts
object SaveContactHelper {

    private const val TAG = "SaveContactHelper"
    private const val POPUP_TAG = "save_contact_popup"

    // Documented contacts-app extra: go back to the calling app once the contact is saved
    private const val EXTRA_FINISH_ON_SAVE = "finishActivityOnSaveCompleted"

    // Keeps the photo well under the ~1MB Intent (Binder) limit; some flavor logos are 4000px
    private const val PHOTO_MAX_SIZE = 512

    // Numbers from the backend that are not yet saved in the phone's contacts (needs READ_CONTACTS)
    fun getMissingNumbers(context: Context, data: GlobalVariableData): List<String> {
        return getBackendNumbers(data).filter { findContact(context, it) == null }
    }

    private fun getBackendNumbers(data: GlobalVariableData): List<String> {
        val vCardNumbers: String? = data.v_card_numbers
        if (vCardNumbers.isNullOrBlank()) return emptyList()

        return vCardNumbers.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    private class SavedContact(val uri: Uri, val displayName: String?)

    // The contact that already holds this number, or null if it is not saved
    private fun findContact(context: Context, phoneNumber: String): SavedContact? {
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        val projection = arrayOf(
            ContactsContract.PhoneLookup._ID,
            ContactsContract.PhoneLookup.LOOKUP_KEY,
            ContactsContract.PhoneLookup.DISPLAY_NAME
        )
        return try {
            context.contentResolver.query(uri, projection, null, null, null)?.use {
                if (it.moveToFirst()) {
                    SavedContact(
                        ContactsContract.Contacts.getLookupUri(it.getLong(0), it.getString(1)),
                        it.getString(2)
                    )
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Contact lookup failed for $phoneNumber", e)
            null
        }
    }

    // When some of the school's numbers are already saved, new numbers go into that same
    // contact instead of creating a duplicate. Prefers the contact with the school's name.
    private fun findExistingSchoolContact(context: Context, data: GlobalVariableData): Uri? {
        val savedContacts = getBackendNumbers(data).mapNotNull { findContact(context, it) }
        return (savedContacts.firstOrNull { it.displayName == data.contact_display_name }
            ?: savedContacts.firstOrNull())?.uri
    }

    fun showSaveContactsPopup(
        activity: Activity,
        data: GlobalVariableData,
        missingNumbers: List<String>
    ) {
        val rootView = activity.findViewById<ViewGroup>(android.R.id.content)
        // Already showing (e.g. dashboard reloaded while the popup is open)
        if (rootView.findViewWithTag<View>(POPUP_TAG) != null) return

        val view = LayoutInflater.from(activity).inflate(R.layout.save_contact_popup, null)
        view.tag = POPUP_TAG

        val alertTitle: TextView = view.findViewById(R.id.alertTitle)
        val alertMessage: TextView = view.findViewById(R.id.alertMessage)
        alertTitle.text = data.contact_alert_title
        alertMessage.text = data.contact_alert_content
        // caller name in the illustration = the name the contact is saved with (API contact_display_name)
        view.findViewById<TextView>(R.id.lblScpCallerName).text =
            data.contact_display_name?.takeIf { it.isNotBlank() } ?: activity.getString(R.string.app_name)

        // lblSave is the button row (icon + label) in the redesigned popup
        val btnSave: View = view.findViewById(R.id.lblSave)
        val btnNo: TextView = view.findViewById(R.id.lblNo)

        val dimView = View(activity).apply {
            setBackgroundColor(AppColors.get(R.color.sc_scp_scrim)) // design scrim
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
            isClickable = true // prevent clicks on background
        }

        val marginInPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 20f, activity.resources.displayMetrics
        ).toInt()

        val popupLayoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.CENTER
            setMargins(marginInPx, 0, marginInPx, 0)
        }

        rootView.addView(dimView)
        rootView.addView(view, popupLayoutParams)

        val closePopup = {
            rootView.removeView(view)
            rootView.removeView(dimView)
        }

        btnSave.setOnClickListener {
            closePopup()
            saveContacts(activity, data, missingNumbers)
        }
        btnNo.setOnClickListener {
            closePopup()
        }
        // design: the close (X) button and a tap on the dimmed background also dismiss
        view.findViewById<View>(R.id.btnScpClose).setOnClickListener { closePopup() }
        dimView.setOnClickListener { closePopup() }
        dimView.isFocusable = true
        dimView.isFocusableInTouchMode = true
    }

    // Opens the contacts app pre-filled; the user confirms the save there
    private fun saveContacts(
        activity: Activity,
        data: GlobalVariableData,
        missingNumbers: List<String>
    ) {
        val existingContactUri = findExistingSchoolContact(activity, data)
        val contactData = ArrayList<ContentValues>()

        // Only a new contact gets the logo; keep the photo of an existing one
        if (existingContactUri == null) {
            getContactPhoto(activity)?.let { photo ->
                contactData.add(ContentValues().apply {
                    put(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE
                    )
                    put(ContactsContract.CommonDataKinds.Photo.PHOTO, photo)
                })
            }
        }

        for (number in missingNumbers) {
            contactData.add(ContentValues().apply {
                put(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                )
                put(ContactsContract.CommonDataKinds.Phone.NUMBER, number)
                put(
                    ContactsContract.CommonDataKinds.Phone.TYPE,
                    ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                )
            })
        }

        val intent = if (existingContactUri != null) {
            // Add the new numbers to the contact that is already saved
            Intent(Intent.ACTION_EDIT).apply {
                setDataAndType(existingContactUri, ContactsContract.Contacts.CONTENT_ITEM_TYPE)
            }
        } else {
            Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI).apply {
                putExtra(ContactsContract.Intents.Insert.NAME, data.contact_display_name)
            }
        }.apply {
            putParcelableArrayListExtra(ContactsContract.Intents.Insert.DATA, contactData)
            // Return to our app after Save instead of staying in the contacts app
            putExtra(EXTRA_FINISH_ON_SAVE, true)
        }

        try {
            activity.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "No contacts app available", e)
            Toast.makeText(
                activity,
                R.string.something_went_wrong_please_try_again_later,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // School logo scaled down to PHOTO_MAX_SIZE. inScaled=false stops the density-less
    // drawable from being scaled up 3x on xxhdpi phones (OOM on large flavor logos)
    private fun getContactPhoto(context: Context): ByteArray? {
        return try {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inScaled = false
            }
            BitmapFactory.decodeResource(context.resources, R.drawable.school_splash_logo, bounds)

            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= PHOTO_MAX_SIZE &&
                bounds.outHeight / (sampleSize * 2) >= PHOTO_MAX_SIZE
            ) {
                sampleSize *= 2
            }

            val decoded = BitmapFactory.decodeResource(
                context.resources,
                R.drawable.school_splash_logo,
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inScaled = false
                }
            ) ?: return null

            val scale = PHOTO_MAX_SIZE.toFloat() / maxOf(decoded.width, decoded.height)
            val bitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt(),
                    (decoded.height * scale).toInt(),
                    true
                )
            } else {
                decoded
            }

            ByteArrayOutputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.toByteArray()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to load contact photo", e)
            null
        }
    }
}
