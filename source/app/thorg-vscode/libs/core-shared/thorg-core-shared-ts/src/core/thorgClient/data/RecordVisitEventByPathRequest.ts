import { VisitAction } from './VisitAction';

export interface RecordVisitEventByPathRequest {
  notePath: string;
  action: VisitAction;
  timestampMillisSinceEpoch: number;
}
