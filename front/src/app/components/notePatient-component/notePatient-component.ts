import { Component, computed, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, catchError, skip, switchMap, takeUntil } from 'rxjs';
import { Note, NoteRequest, RiskStatus } from '../../models/noteRequest-model';
import { NotesPatientService } from '../../services/notesPatient-service';

@Component({
  imports: [ReactiveFormsModule],
  standalone: true,
  selector: 'app-note-patient-component',
  styleUrl: '../note-component/note-component.css',
  templateUrl: './notePatient-component.html',
  providers: [NotesPatientService],
})
export class NotePatientComponent implements OnInit {
  private noteService = inject(NotesPatientService);
  private route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);

  errorMessage = signal<string | null>(null);
  successMessage = signal<string | null>(null);
  patientId = signal<number | null>(null);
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
    this.route.paramMap.pipe(
      switchMap(params => {
        this.noteService.clearNotes();
        this.patientId.set(null);
        this.resetForm();
        const rawId = params.get('patientId');
        const id = rawId !== null && /^[1-9]\d*$/.test(rawId) ? Number(rawId) : NaN;
        if (rawId === null || !Number.isSafeInteger(id)) {
          this.errorMessage.set('Identifiant du patient invalide.');
          return EMPTY;
        }
        this.patientId.set(id);
        this.noteForm.controls.patientId.setValue(id);
        return this.noteService.loadNotesByPatientId(rawId).pipe(
          catchError(() => {
            this.errorMessage.set('Impossible de charger les notes.');
            return EMPTY;
          }),
        );
      }),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe();
  }

  editNote(note: Note): void {
    this.editingId.set(note.id);
    this.noteForm.reset({ ...note, patientId: this.patientId() });
    this.successMessage.set(null);
    this.errorMessage.set(null);
  }

  submitForm(): void {
    this.noteForm.markAllAsTouched();
    const { height, weight, isSmoker, hemoglobin, cholesterol, microalbumin, patientNote } = this.noteForm.getRawValue();
    const patientId = this.patientId();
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

    request.pipe(
      takeUntil(this.route.paramMap.pipe(skip(1))),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe({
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
    this.noteService.deleteNote(note.id).pipe(
      takeUntil(this.route.paramMap.pipe(skip(1))),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe({
      next: () => {
        if (this.editingId() === note.id) {
          this.resetForm();
        }
        this.errorMessage.set(null);
        this.successMessage.set('Note supprimée.');
      },
      error: () => {
        this.successMessage.set(null);
        this.errorMessage.set('Impossible de supprimer la note.');
      },
    });
  }

  resetForm(): void {
    this.noteForm.reset({ patientId: this.patientId() });
    this.editingId.set(null);
    this.successMessage.set(null);
    this.errorMessage.set(null);
  }
}
