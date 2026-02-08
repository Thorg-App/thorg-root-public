/**
 * This structure should allow us to have type-safety for the
 * fields we do know and carry the fields that we don't know with the structure without loosing them. */
export interface NoteFrontmatter {
  id: string;
  title?: string;
  desc?: string;

  // Allow other unknown fields to be present
  [key: string]: unknown;
}
