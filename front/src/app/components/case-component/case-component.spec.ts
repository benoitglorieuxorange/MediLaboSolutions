import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router, RouterLink } from '@angular/router';
import { By } from '@angular/platform-browser';
import { CaseModel } from '../../models/case.model';
import { CaseService } from '../../services/case.service';
import { CaseComponent } from './case-component';

describe('CaseComponent', () => {
  let component: CaseComponent;
  let fixture: ComponentFixture<CaseComponent>;
  let http: HttpTestingController;
  const patient: CaseModel = {
    id: 'case-1', firstName: 'Alice', lastName: 'Dupont',
    dateNaissance: '1990-01-01', sexe: 'F', phoneNumber: '0102030405',
    adresse: { numero: '1', line1: 'Rue du Centre', ville: 'Paris', codePostal: '75001' },
    status: 'ACTIVE',
  };
  const patients: CaseModel[] = [
    patient,
    { ...patient, id: 'case-2', firstName: 'Dupont', lastName: 'Martin' },
    { ...patient, id: 'case-3', lastName: 'Dupond' },
  ];

  function search(value: string): void {
    const input: HTMLInputElement = fixture.nativeElement.querySelector('#search-lastname');
    input.value = value;
    input.dispatchEvent(new Event('input'));
    fixture.nativeElement.querySelector('.search-form')
      .dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CaseComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(CaseComponent);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('http://localhost:8080/cases').flush(patients);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('propose les notes du dossier aux administrateurs et aux médecins', () => {
    const buttons = () => fixture.nativeElement.querySelectorAll('tbody tr:first-child .btn-update');
    component.userRole = 'ADMIN';
    fixture.detectChanges();
    const link = fixture.debugElement.query(By.directive(RouterLink)).injector.get(RouterLink);
    expect(TestBed.inject(Router).serializeUrl(link.urlTree!)).toBe('/cases/case-1/notes');
    component.userRole = 'MEDIC';
    fixture.detectChanges();
    expect(buttons().length).toBe(1);
    component.userRole = 'USER';
    fixture.detectChanges();
    expect(buttons().length).toBe(0);
  });

  it('affiche le risque de la dernière note uniquement pour un médecin', () => {
    const note = (id: string, patientId: number, riskState: string) =>
      ({ id, patientId, isSmoker: false, patientNote: 'n', riskState });
    const cells = () => Array.from<HTMLElement>(fixture.nativeElement.querySelectorAll('tbody tr'))
      .map(row => row.children[3]?.textContent?.trim());

    expect(fixture.nativeElement.querySelectorAll('thead th').length).toBe(4);

    component.userRole = 'MEDIC';
    component.ngOnInit();
    http.expectOne('http://localhost:8080/cases').flush(
      [{ ...patient, id: '1' }, { ...patient, id: '2' }, { ...patient, id: '3' }]);
    http.expectOne('http://localhost:8080/api/notes').flush([
      note('6b11741447b7354c19c072bb', 1, 'IN_DANGER'),
      note('6b11741447b7354c19c072aa', 1, 'NONE'),
      note('6b11741447b7354c19c072cc', 3, 'BORDERLINE'),
    ]);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('thead th')[3].textContent).toContain('Risque');
    expect(cells()).toEqual(['En danger', '-', 'Risque limite']);
  });

  it('filtre les noms partiels sans tenir compte de la casse ni des espaces autour', () => {
    search('  dUPo  ');

    expect(component.filteredCases().map(patient => patient.id)).toEqual(['case-1', 'case-3']);
    const rows = fixture.nativeElement.querySelectorAll('tbody tr');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Dupont');
    expect(rows[1].textContent).toContain('Dupond');
  });

  it('attend la soumission et recherche uniquement dans le nom de famille', () => {
    component.searchForm.controls.lastName.setValue('Dupont');
    expect(component.filteredCases()).toEqual(patients);

    fixture.nativeElement.querySelector('.search-form button').click();
    fixture.detectChanges();

    expect(component.filteredCases()).toEqual([patient]);
    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(1);
  });

  it('reaffiche tous les dossiers pour une recherche vide', () => {
    search('Dupont');
    search('   ');

    expect(component.filteredCases()).toEqual(patients);
    expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(3);
  });

  it('indique quand aucun dossier ne correspond', () => {
    search('Inconnu');

    expect(component.filteredCases()).toEqual([]);
    expect(fixture.nativeElement.querySelector('tbody').textContent)
      .toContain('Aucun dossier ne correspond à la recherche.');
  });

  it('conserve le filtre lorsque les dossiers sont mis a jour', () => {
    search('Dupont');
    const updatedPatient = { ...patient, lastName: 'Martin' };
    TestBed.inject(CaseService).updateCase(patient.id, updatedPatient).subscribe();
    http.expectOne(`http://localhost:8080/cases/${patient.id}`).flush(updatedPatient);
    fixture.detectChanges();

    expect(component.filteredCases()).toEqual([]);
    expect(component.caseList().length).toBe(3);
  });
});
