import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { BehaviorSubject } from 'rxjs';
import { Note, NoteResponse } from '../../models/noteRequest-model';
import { NotePatientComponent } from './notePatient-component';

describe('NotePatientComponent', () => {
  let fixture: ComponentFixture<NotePatientComponent>;
  let component: NotePatientComponent;
  let http: HttpTestingController;
  let params: BehaviorSubject<ReturnType<typeof convertToParamMap>>;
  const api = 'http://localhost:8080/api/notes';
  const note: Note = {
    id: 'note-1', patientId: 12, height: 170, weight: 70, isSmoker: false,
    hemoglobin: 12, cholesterol: 2, microalbumin: 1, patientNote: 'Observation',
    riskStatus: 'NONE',
  };
  const response = ({ riskStatus, ...rest }: Note): NoteResponse => ({ ...rest, riskState: riskStatus });

  beforeEach(() => {
    params = new BehaviorSubject(convertToParamMap({ patientId: '12' }));
    TestBed.configureTestingModule({
      imports: [NotePatientComponent],
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        { provide: ActivatedRoute, useValue: { paramMap: params.asObservable() } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(NotePatientComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
    http.expectOne(`${api}/patient/12`).flush([response(note)]);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('affiche les notes du patient et préremplit son identifiant non modifiable', () => {
    expect(fixture.nativeElement.querySelector('tbody').textContent).toContain('Observation');
    const input: HTMLInputElement = fixture.nativeElement.querySelector('#note-patient');
    expect(input.value).toBe('12');
    expect(input.readOnly).toBe(true);
  });

  it('crée une note pour le patient et conserve son identifiant après réinitialisation', () => {
    component.noteForm.reset(note);
    component.submitForm();
    const request = http.expectOne(api);
    expect(request.request.method).toBe('POST');
    expect(request.request.body.patientId).toBe(12);
    const { riskStatus, ...noteResponseDto } = note;
    request.flush({ noteResponseDto: { ...noteResponseDto, id: 'note-2' }, processResponseDto: { riskState: riskStatus } });
    expect(component.noteList().length).toBe(2);
    expect(component.noteForm.controls.patientId.value).toBe(12);
  });

  it('modifie et supprime la note sélectionnée', () => {
    component.editNote(note);
    component.noteForm.controls.patientNote.setValue('Modifiée');
    component.submitForm();
    const update = http.expectOne(`${api}/note-1`);
    expect(update.request.method).toBe('PUT');
    expect(update.request.body.patientId).toBe(12);
    const { riskStatus, ...noteResponseDto } = note;
    update.flush({ noteResponseDto: { ...noteResponseDto, patientNote: 'Modifiée' }, processResponseDto: { riskState: riskStatus } });
    expect(component.noteList()[0].patientNote).toBe('Modifiée');
    component.deleteNote(component.noteList()[0]);
    const deletion = http.expectOne(`${api}/note-1`);
    expect(deletion.request.method).toBe('DELETE');
    deletion.flush(null);
    expect(component.noteList()).toEqual([]);
  });

  it('efface les notes précédentes et recharge lors du changement de patient', () => {
    params.next(convertToParamMap({ patientId: '13' }));
    expect(component.noteList()).toEqual([]);
    expect(component.noteForm.controls.patientId.value).toBe(13);
    http.expectOne(`${api}/patient/13`).flush([response({ ...note, patientId: 13 })]);
    expect(component.noteList()[0].patientId).toBe(13);
  });

  it('signale un identifiant non numérique sans envoyer de requête', () => {
    params.next(convertToParamMap({ patientId: 'case-1' }));
    fixture.detectChanges();
    expect(component.errorMessage()).toBe('Identifiant du patient invalide.');
    expect(component.noteList()).toEqual([]);
    expect(fixture.nativeElement.querySelector('#note-patient')).toBeNull();
    http.expectNone(`${api}/patient/case-1`);
  });

  it('refuse une réponse contenant les notes d’un autre patient', () => {
    params.next(convertToParamMap({ patientId: '13' }));
    http.expectOne(`${api}/patient/13`).flush([response(note)]);
    expect(component.noteList()).toEqual([]);
    expect(component.errorMessage()).toBe('Impossible de charger les notes.');
  });
});
