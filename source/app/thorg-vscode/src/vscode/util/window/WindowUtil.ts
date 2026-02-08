import vscode, { ViewColumn } from 'vscode';

export interface WindowUtil {
  getActiveEditorViewColumnOr(fallback: ViewColumn): ViewColumn;

  getActiveEditorViewColumnOrUndefined(): ViewColumn | undefined;
}

export class WindowUtilImpl implements WindowUtil {
  getActiveEditorViewColumnOrUndefined(): ViewColumn | undefined {
    return vscode.window.activeTextEditor ? vscode.window.activeTextEditor.viewColumn : undefined;
  }

  getActiveEditorViewColumnOr(fallback: ViewColumn): ViewColumn {
    const column = vscode.window.activeTextEditor ? vscode.window.activeTextEditor.viewColumn : undefined;

    return column ? column : fallback;
  }
}
