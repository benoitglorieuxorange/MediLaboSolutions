import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Note, NoteRequest, RiskStatus } from '../../models/noteRequest-model';
import { NotesService } from '../../services/note-service';

@Component({
  imports: [ReactiveFormsModule],
  standalone: true,
  selector: 'app-note-component',
  styleUrl: './note-component.css',
  templateUrl: './note-component.html',
})
export class NoteComponent implements OnInit {
  private noteService = inject(NotesService);

  errorMessage = signal<string | null>(null);
  successMessage = signal<string | null>(null);
  noteList = this.noteService.notes;
  readonly riskStatusLabels: Record<RiskStatus, string> = {
    NONE: 'Aucun risque',
    BORDERLINE: 'Risque limite',
    IN_DANGER: 'En danger',
    EARLY_ONSET: 'Apparition précoce',
  };
  editingId = signal<string | null>(null);
  isEditing = computed(() => this.editingId() !== null);

  noteForm = new FormGroup({
    patientId: new FormControl<number | null>(null, [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]),
    height: new FormControl<number | null>(null, [/* Validators.required, */ Validators.min(0)]),
    weight: new FormControl<number | null>(null, [/* Validators.required, */ Validators.min(0)]),
    isSmoker: new FormControl(false, { nonNullable: true }),
    hemoglobin: new FormControl<number | null>(null, [/* Validators.required, */ Validators.min(0)]),
    cholesterol: new FormControl<number | null>(null, [/* Validators.required, */ Validators.min(0)]),
    microalbumin: new FormControl<number | null>(null, [/* Validators.required, */ Validators.min(0)]),
    patientNote: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });

  ngOnInit(): void {
    this.noteService.loadNotes().subscribe({
      error: () => this.errorMessage.set('Impossible de charger les notes.'),
    });
  }

  editNote(note: Note): void {
    this.editingId.set(note.id);
    this.noteForm.reset(note);
    this.successMessage.set(null);
    this.errorMessage.set(null);
  }

  submitForm(): void {
    this.noteForm.markAllAsTouched();
    const { patientId, height, weight, isSmoker, hemoglobin, cholesterol, microalbumin, patientNote } = this.noteForm.getRawValue();
    if (this.noteForm.invalid || patientId === null) {
      this.successMessage.set(null);
      this.errorMessage.set('Veuillez remplir correctement tous les champs obligatoires.');
      return;
    }

    const note: NoteRequest = {
      patientId,
      height: height ?? undefined,
      weight: weight ?? undefined,
      isSmoker,
      hemoglobin: hemoglobin ?? undefined,
      cholesterol: cholesterol ?? undefined,
      microalbumin: microalbumin ?? undefined,
      patientNote,
    };
    const id = this.editingId();
    const request = id !== null
      ? this.noteService.updateNote(id, note)
      : this.noteService.createNote(note);

    request.subscribe({
      next: () => {
        this.resetForm();
        this.successMessage.set(id !== null ? 'Note modifiée.' : 'Note créée.');
      },
      error: () => {
        this.successMessage.set(null);
        this.errorMessage.set("Erreur lors de l'enregistrement de la note.");
      },
    });
  }

  deleteNote(note: Note): void {
    this.noteService.deleteNote(note.id).subscribe({
      next: () => {
        if (this.editingId() === note.id) {
          this.resetForm();
        }
        this.successMessage.set('Note supprimée.');
        this.errorMessage.set(null);
      },
      error: () => {
        this.successMessage.set(null);
        this.errorMessage.set('Impossible de supprimer la note.');
      },
    });
  }

  resetForm(): void {
    this.noteForm.reset();
    this.editingId.set(null);
    this.successMessage.set(null);
    this.errorMessage.set(null);
  }
}
