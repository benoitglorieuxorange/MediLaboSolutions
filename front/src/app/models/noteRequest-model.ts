// Les valeurs doivent correspondre exactement aux noms de ton enum Java
export type RiskStatus = 'NONE' | 'BORDERLINE' | 'IN_DANGER' | 'EARLY_ONSET';

export interface NoteRequest {
  patientId: number;
  height?: number;
  weight?: number;
  isSmoker?: boolean;
  hemoglobin?: number;
  cholesterol?: number;
  microalbumin?: number;
  patientNote: string;
}

export interface Note extends NoteRequest {
  id: string;
  riskStatus: RiskStatus | null;
}

export interface NoteResponse extends NoteRequest {
  id: string;
  riskState?: RiskStatus | null;
}

export interface NoteMutationResponse {
  noteResponseDto: Omit<Note, 'riskStatus'> & { riskState?: RiskStatus | null };
  processResponseDto: { riskState: RiskStatus };
}
