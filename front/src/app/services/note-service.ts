import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { map, Observable, tap } from 'rxjs';
import { Note, NoteMutationResponse, NoteRequest, NoteResponse, RiskStatus } from '../models/noteRequest-model';

const riskStatuses: readonly RiskStatus[] = ['NONE', 'BORDERLINE', 'IN_DANGER', 'EARLY_ONSET'];

function toNote(response: NoteMutationResponse): Note {
    if (!response?.noteResponseDto?.id || !riskStatuses.includes(response?.processResponseDto?.riskState)) {
        throw new Error('Réponse de note invalide.');
    }
    const { riskState, ...note } = response.noteResponseDto;
    return { ...note, riskStatus: response.processResponseDto.riskState };
}

@Injectable({
  providedIn: 'root'
})

export class NotesService {

    private http= inject(HttpClient);
    private apiUrl = 'http://localhost:8080/api/notes';

    private notesSignal = signal<Note[]>([]);

    notes = this.notesSignal.asReadonly();

    // GetAllNotes : recuperer toutes les notes
    loadNotes(): Observable<Note[]> {
        return this.http.get<NoteResponse[]>(this.apiUrl).pipe(
            map(notes => notes.map(response => {
                if (!response?.id || (response.riskState != null && !riskStatuses.includes(response.riskState))) {
                    throw new Error('Réponse de note invalide.');
                }
                const { riskState, ...note } = response;
                return { ...note, riskStatus: riskState ?? null };
            })),
            tap(notes => this.notesSignal.set(notes))
        );
    }

    // CreateNote : créer une nouvelle note
    createNote(noteRequest: NoteRequest): Observable<Note> {
        return this.http.post<NoteMutationResponse>(this.apiUrl, noteRequest).pipe(
            map(toNote),
            tap(newNote => {
                this.notesSignal.update(notes => [...notes, newNote]);
            })
        );
    }

    //DeleteNote : Supprimer une note existante
    deleteNote(noteId: string): Observable<void> {
        return this.http.delete<void>(`${this.apiUrl}/${encodeURIComponent(noteId)}`).pipe(
            tap(() => {
                this.notesSignal.update(notes =>
                    notes.filter(n => n.id !== noteId));
            })
        );
    }

    //UpdateNote : Mettre à jour une note existante
    updateNote(noteId: string, noteRequest: NoteRequest): Observable<Note> {
        return this.http.put<NoteMutationResponse>(`${this.apiUrl}/${encodeURIComponent(noteId)}`, noteRequest).pipe(
            map(toNote),
            tap(updatedNote => {
                this.notesSignal.update(notes =>
                    notes.map(n => n.id === noteId ? updatedNote : n));
            })
        );
    }

}
