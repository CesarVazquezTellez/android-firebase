package com.franlop.android_firebase.utils

import android.content.Context
import android.util.Log
import com.franlop.android_firebase.model.Note
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreManager(context: Context) {
    private val firestore = FirebaseFirestore.getInstance()

    private val auth = AuthManager(context)
    var userId = auth.getCurrentUser()?.uid

    suspend fun addNote(note: Note) {
        note.userId = userId.toString()
        firestore.collection("notes").add(note).await()
    }

    suspend fun updateNote(note: Note) {
        val noteRef = note.id?.let { firestore.collection("notes").document(it) }
        noteRef?.set(note)?.await()
    }

    suspend fun deleteNote(noteId: String) {
        val noteRef = firestore.collection("notes").document(noteId)
        noteRef.delete().await()
    }

    // Emite las notas del usuario cada vez que cambia la colección
    fun getNotesFlow(): Flow<List<Note>> = callbackFlow {
        val notesRef = firestore.collection("notes")
            .whereEqualTo("userId", userId).orderBy("title")

        val subscription = notesRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                // Esta consulta (filtro + orden) necesita un índice compuesto.
                // El mensaje de error trae el enlace para crearlo en la consola.
                Log.e("FirestoreManager", "Error al leer las notas", error)
            }
            snapshot?.let { querySnapshot ->
                val notes = mutableListOf<Note>()
                for (document in querySnapshot.documents) {
                    val note = document.toObject(Note::class.java)
                    note?.id = document.id
                    note?.let { notes.add(it) }
                }
                trySend(notes)
            }
        }
        awaitClose { subscription.remove() }
    }
}
