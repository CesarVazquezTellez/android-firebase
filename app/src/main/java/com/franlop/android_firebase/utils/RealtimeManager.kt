package com.franlop.android_firebase.utils

import android.content.Context
import android.util.Log
import com.franlop.android_firebase.model.Contact
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class RealtimeManager(context: Context) {
    private val databaseReference: DatabaseReference =
        FirebaseDatabase.getInstance().reference.child("contacts")
    private val authManager = AuthManager(context)

    fun addContact(contact: Contact) {
        val key = databaseReference.push().key
        if (key != null) {
            databaseReference.child(key).setValue(contact)
        }
    }

    fun deleteContact(contactId: String) {
        databaseReference.child(contactId).removeValue()
    }

    fun updateContact(contactId: String, updatedContact: Contact) {
        databaseReference.child(contactId).setValue(updatedContact)
    }

    // Emite la lista de contactos del usuario cada vez que cambia algo en la base de datos
    fun getContactsFlow(): Flow<List<Contact>> {
        val idFilter = authManager.getCurrentUser()?.uid
        return callbackFlow {
            val listener = databaseReference.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val contacts = snapshot.children.mapNotNull { child ->
                        val contact = child.getValue(Contact::class.java)
                        child.key?.let { contact?.copy(key = it) }
                    }
                    trySend(contacts.filter { it.uid == idFilter })
                }

                override fun onCancelled(error: DatabaseError) {
                    // Pasa al cerrar sesión: las reglas ya no dejan leer. Se cierra sin lanzar la excepción
                    // para que la app no truene.
                    Log.e("RealtimeManager", "Error al leer los contactos", error.toException())
                    close()
                }
            })
            awaitClose { databaseReference.removeEventListener(listener) }
        }
    }
}
