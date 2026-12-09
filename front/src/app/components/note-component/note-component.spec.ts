import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Note, NoteResponse } from '../../models/noteRequest-model';
import { NoteComponent } from './note-component';

describe('NoteComponent', () => {
  let fixture: ComponentFixture<NoteComponent>;
  let component: NoteComponent;
  let http: HttpTestingController;

  const first: Note = {
    id: 'note-1', patientId: 1, height: 170, weight: 70, isSmoker: false,
    hemoglobin: 12, cholesterol: 2, microalbumin: 1, patientNote: 'Première note',
    riskStatus: 'NONE',
  };
  const second: Note = { ...first, id: 'note-2', patientNote: 'Deuxième note', riskStatus: 'BORDERLINE' };
  const toResponse = ({ riskStatus, ...note }: Note): NoteResponse => ({
    ...note, riskState: riskStatus,
  });

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [NoteComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(NoteComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/api/notes').flush([first, second].map(toResponse));
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('affiche les notes et les actions pour chaque ligne', () => {
    const rows = fixture.nativeElement.querySelectorAll('tbody tr');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Première note');
    expect(rows[0].textContent).toContain('Aucun risque');
    expect(rows[1].textContent).toContain('Risque limite');
    expect(rows[0].querySelectorAll('button').length).toBe(2);
  });

  it('affiche tous les statuts de risque retournés par le serveur', () => {
    component.ngOnInit();
    const notes: Note[] = [
      first,
      second,
      { ...first, id: 'note-3', riskStatus: 'IN_DANGER' },
      { ...first, id: 'note-4', riskStatus: 'EARLY_ONSET' },
    ];
    http.expectOne('http://localhost:8080/api/notes').flush(notes.map(toResponse));
    fixture.detectChanges();

    const rows = fixture.nativeElement.querySelectorAll('tbody tr');
    expect(rows[2].textContent).toContain('En danger');
    expect(rows[3].textContent).toContain('Apparition précoce');
  });

  it('crée une note sans envoyer son identifiant', () => {
    component.noteForm.reset(first);
    component.submitForm();
    const request = http.expectOne('http://localhost:8080/api/notes');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).not.toHaveProperty('id');
    expect(request.request.body).not.toHaveProperty('riskStatus');
    const { riskStatus, ...noteResponseDto } = first;
    request.flush({
      noteResponseDto: { ...noteResponseDto, id: 'note-3', patientId: 2 },
      processResponseDto: { riskState: 'IN_DANGER' },
    });
    expect(component.noteList().length).toBe(3);
    expect(component.noteList()[2]).toEqual({ ...noteResponseDto, id: 'note-3', patientId: 2, riskStatus: 'IN_DANGER' });
    expect(component.successMessage()).toBe('Note créée.');
    fixture.detectChanges();
    const row = fixture.nativeElement.querySelectorAll('tbody tr')[2];
    expect(row.textContent).toContain('En danger');
    expect(row.textContent).toContain('2');
    component.ngOnInit();
    http.expectOne('http://localhost:8080/api/notes')
      .flush(component.noteList().map(toResponse));
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelectorAll('tbody tr')[2].textContent).toContain('En danger');
    component.editNote(component.noteList()[2]);
    expect(component.editingId()).toBe('note-3');
  });

  it('enregistre une note sans taille, poids ni analyses', () => {
    component.noteForm.reset({ patientId: 1, patientNote: 'Note simple' });
    component.submitForm();
    const request = http.expectOne('http://localhost:8080/api/notes');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.patientNote).toBe('Note simple');
    expect(request.request.body.height).toBeUndefined();
    request.flush({
      noteResponseDto: { id: 'note-3', patientId: 1, isSmoker: false, patientNote: 'Note simple' },
      processResponseDto: { riskState: 'NONE' },
    });
    expect(component.successMessage()).toBe('Note créée.');
  });

  it('conserve et affiche une note longue avec ses retours à la ligne', () => {
    const longNote = `${'Observation clinique détaillée. '.repeat(60)}\n\n${'Suivi du patient. '.repeat(40)}`;
    component.noteForm.reset(first);
    const textarea: HTMLTextAreaElement = fixture.nativeElement.querySelector('#note-content');
    textarea.value = longNote;
    textarea.dispatchEvent(new Event('input'));
    component.submitForm();

    const request = http.expectOne('http://localhost:8080/api/notes');
    expect(request.request.body.patientNote).toBe(longNote);
    const { riskStatus, ...noteResponseDto } = first;
    request.flush({
      noteResponseDto: { ...noteResponseDto, id: 'note-3', patientNote: longNote },
      processResponseDto: { riskState: riskStatus },
    });
    fixture.detectChanges();

    const contents = fixture.nativeElement.querySelectorAll('.note-content');
    expect(contents[2].textContent).toBe(longNote);
    component.editNote(component.noteList()[2]);
    fixture.detectChanges();
    expect(textarea.value).toBe(longNote);
  });

  it('modifie seulement la note sélectionnée pour un même patient', () => {
    component.editNote(second);
    component.noteForm.controls.patientNote.setValue('Modifiée');
    component.submitForm();
    const request = http.expectOne('http://localhost:8080/api/notes/note-2');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).not.toHaveProperty('riskStatus');
    const { riskStatus, ...noteResponseDto } = second;
    request.flush({
      noteResponseDto: { ...noteResponseDto, patientNote: 'Modifiée', height: 171, riskState: null },
      processResponseDto: { riskState: 'IN_DANGER' },
    });
    expect(component.noteList().map(note => note.patientNote)).toEqual(['Première note', 'Modifiée']);
    expect(component.noteList()[0]).toEqual(first);
    expect(component.noteList()[1]).toEqual({
      ...noteResponseDto, patientNote: 'Modifiée', height: 171, riskStatus: 'IN_DANGER',
    });
    expect(component.isEditing()).toBe(false);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelectorAll('tbody tr')[1].textContent).toContain('En danger');
    component.ngOnInit();
    http.expectOne('http://localhost:8080/api/notes')
      .flush(component.noteList().map(toResponse));
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelectorAll('tbody tr')[1].textContent).toContain('En danger');
    component.editNote(component.noteList()[1]);
    expect(component.editingId()).toBe('note-2');
    expect(component.noteForm.controls.height.value).toBe(171);
  });

  it('supprime seulement la note sélectionnée et annule sa modification', () => {
    component.editNote(first);
    component.deleteNote(first);
    const request = http.expectOne('http://localhost:8080/api/notes/note-1');
    expect(request.request.method).toBe('DELETE');
    request.flush(null);
    expect(component.noteList()).toEqual([second]);
    expect(component.isEditing()).toBe(false);
  });

  it('ne transmet pas un formulaire invalide', () => {
    component.submitForm();
    http.expectNone('http://localhost:8080/api/notes');
    expect(component.errorMessage()).toBeTruthy();
  });

  it('signale un statut de risque invalide au chargement sans remplacer les notes', () => {
    component.ngOnInit();
    http.expectOne('http://localhost:8080/api/notes').flush([
      toResponse(first),
      { ...toResponse(second), riskState: 'UNKNOWN' as never },
    ]);

    expect(component.noteList()).toEqual([first, second]);
    expect(component.errorMessage()).toBe('Impossible de charger les notes.');
  });

  it('signale une réponse de création sans statut de risque', () => {
    component.noteForm.reset(first);
    component.submitForm();
    const { riskStatus, ...noteResponseDto } = first;
    http.expectOne('http://localhost:8080/api/notes').flush({ noteResponseDto });
    expect(component.noteList()).toEqual([first, second]);
    expect(component.errorMessage()).toBe("Erreur lors de l'enregistrement de la note.");
  });

  it('signale une réponse de modification sans statut de risque sans remplacer la note', () => {
    component.editNote(second);
    component.submitForm();
    const { riskStatus, ...noteResponseDto } = second;
    http.expectOne('http://localhost:8080/api/notes/note-2').flush({
      noteResponseDto: { ...noteResponseDto, riskState: null },
      processResponseDto: { riskState: null },
    });
    expect(component.noteList()).toEqual([first, second]);
    expect(component.isEditing()).toBe(true);
    expect(component.errorMessage()).toBe("Erreur lors de l'enregistrement de la note.");
  });

  it('affiche une erreur lorsque la suppression échoue', () => {
    component.deleteNote(first);
    http.expectOne('http://localhost:8080/api/notes/note-1')
      .flush('Erreur', { status: 500, statusText: 'Server Error' });
    expect(component.noteList()).toEqual([first, second]);
    expect(component.errorMessage()).toBe('Impossible de supprimer la note.');
  });
});
