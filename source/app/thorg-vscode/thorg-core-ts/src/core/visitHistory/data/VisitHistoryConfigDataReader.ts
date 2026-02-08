import { VisitHistoryConfigData } from './VisitHistoryConfigData';

export interface VisitHistoryConfigDataReader {
  readUnchecked(): Promise<VisitHistoryConfigData>;
}
