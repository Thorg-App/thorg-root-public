export class ThorgViewTypes {
  // static create view type
  public static createViewType(viewName: string): string {
    return `thorg${viewName}`;
  }

  public static isThorgViewType(viewType?: string): boolean {
    if (!viewType) {
      return false;
    }

    return viewType.startsWith('thorg');
  }
}
