import { MinVisitationThresholdMillis } from '@thorg/core-shared';

export interface VisitHistoryConfigData {
  minVisitationFocusTimeMillis: MinVisitationThresholdMillis;
  autoUnfocusTtlSeconds: number;
}
