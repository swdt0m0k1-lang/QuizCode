// ファイル名: /src/util/HtmlEscapeUtil.java
package util;

/**
 * HtmlEscapeUtil
 * ------------------------------------------------------------
 * 役割:
 *  - コードスニペットやテキストを
 *    「HTML表示しても安全な文字列」に変換するユーティリティ。
 *
 * 主な機能:
 *  1) インデント補正（先頭の無駄なインデントを揃える）
 *  2) HTMLエスケープ（XSS防止）
 *
 * 想定用途:
 *  - JSP上でコードを <pre> や <code> として表示する
 *  - DBに保存されているコードをそのまま安全に描画する
 *
 * 設計方針:
 *  - フレームワークに依存しない
 *  - 軽量・副作用なし（入力→出力だけ）
 *  - null安全
 */
public class HtmlEscapeUtil {

	/* =========================================================
	 * 公開API
	 * ========================================================= */

	/**
	 * HTMLエスケープ + インデント補正をまとめて行う。
	 *
	 * 処理順:
	 *  1) インデントを正規化（normalizeIndent）
	 *  2) HTMLエスケープ
	 *
	 * @param code 表示対象のコード文字列（null可）
	 * @return エスケープ済み・整形済み文字列（nullは空文字に変換）
	 *
	 * 使いどころ:
	 *  - JSPで ${...} や <%= ... %> に渡す直前
	 *  - XSS対策を確実にしつつ、見た目も整えたい場合
	 */
	public static String escapeAndNormalize(String code) {
		// null安全：nullなら空文字を返す
		if (code == null)
			return "";

		// ① インデント補正
		String normalized = normalizeIndent(code);

		// ② HTMLエスケープ
		//    表示時にタグやスクリプトとして解釈されないようにする
		return normalized
				.replace("&", "&amp;") // 最優先（他のエスケープ文字を壊さない）
				.replace("<", "&lt;")
				.replace(">", "&gt;")
				.replace("\"", "&quot;")
				.replace("'", "&#39;");
	}

	/* =========================================================
	 * 内部処理
	 * ========================================================= */

	/**
	 * コード全体のインデントを揃える。
	 *
	 * 目的:
	 *  - JSPやDBに保存されているコードは、
	 *    親要素や貼り付け元の都合で「全体が右にズレている」ことが多い。
	 *  - その共通インデントを除去し、見やすく表示する。
	 *
	 * 処理内容:
	 *  1) 行単位に分割
	 *  2) 先頭の空行をすべて削除
	 *  3) 空行を除いた中で「最小インデント幅」を求める
	 *  4) 全行からその分だけインデントを削除
	 *
	 * 例:
	 * <pre>
	 *     public void test() {
	 *         System.out.println("hi");
	 *     }
	 * </pre>
	 *
	 * → 正規化後
	 *
	 * <pre>
	 * public void test() {
	 *     System.out.println("hi");
	 * }
	 * </pre>
	 *
	 * @param code 元のコード文字列（null不可）
	 * @return インデント補正後の文字列
	 */
	private static String normalizeIndent(String code) {
		// 改行で分割（LF想定）
		String[] lines = code.split("\n");

		/* -----------------------------------------
		 * 1) 先頭の空行をスキップ
		 * ----------------------------------------- */
		int start = 0;
		while (start < lines.length && lines[start].trim().isEmpty()) {
			start++;
		}

		/* -----------------------------------------
		 * 2) 最小インデント幅を計算
		 * ----------------------------------------- */
		int minIndent = Integer.MAX_VALUE;

		for (int i = start; i < lines.length; i++) {
			String line = lines[i];

			// 空行はインデント計算の対象外
			if (line.trim().isEmpty())
				continue;

			// 先頭から最初の非空白文字までの位置 = インデント幅
			int indent = line.indexOf(line.trim());
			if (indent < minIndent)
				minIndent = indent;
		}

		/* -----------------------------------------
		 * 3) 各行から最小インデントを削除
		 * ----------------------------------------- */
		StringBuilder sb = new StringBuilder();

		for (int i = start; i < lines.length; i++) {
			String line = lines[i];

			if (line.length() >= minIndent) {
				sb.append(line.substring(minIndent));
			} else {
				// 念のため（通常はここに来ない）
				sb.append(line);
			}
			sb.append("\n");
		}

		// 末尾の余分な改行や空白を除去
		return sb.toString().trim();
	}
}
