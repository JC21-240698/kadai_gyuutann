package search;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import mygoogle.ai.studio.GoogleAIStudioAPI;

/**
 * 牛タン店の問い合わせ振り分けサーブレット。
 * 問い合わせ内容を Google AI Studio に投げ、
 * 「概略」「メニュー」「通販」「その他」のいずれかを受け取って
 * 該当ページへリダイレクトする。
 */
@WebServlet("/search")
public class GyutanSearch extends HttpServlet {
	private static final long serialVersionUID = 1L;

	private static final String TOP_PAGE = "index.html";
	private static final String OVERVIEW_PAGE = "overview.html";
	private static final String MENU_PAGE = "menu.html";
	private static final String MAILORDER_PAGE = "mailorder.html";

	public GyutanSearch() {
		super();
	}

	/** 直接URLを開かれた場合はトップページへ */
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.sendRedirect(request.getContextPath() + "/" + TOP_PAGE);
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.setCharacterEncoding("utf-8");

		// 問い合わせ内容の取り込み
		String question = request.getParameter("question");

		// 空欄・null の場合はトップページへ
		if (question == null || question.trim().isEmpty()) {
			redirect(request, response, TOP_PAGE);
			return;
		}

		String page = TOP_PAGE;
		try {
			// APIインタフェースクラスのインスタンスを作り、質問を投入
			GoogleAIStudioAPI api = new GoogleAIStudioAPI();
			String ans = api.getAnswer(buildPrompt(question.trim()));
			page = decidePage(ans);
		} catch (Exception e) {
			// API呼び出しに失敗した場合もトップページへ
			e.printStackTrace();
		}

		redirect(request, response, page);
	}

	/** AIが「概略/メニュー/通販/その他」のどれかだけを返すようプロンプトを組み立てる */
	private String buildPrompt(String question) {
		StringBuilder sb = new StringBuilder();
		sb.append("あなたは仙台の牛タン専門店の問い合わせ振り分け担当です。\n");
		sb.append("お客様の問い合わせ内容を、次の4つのいずれかに分類してください。\n\n");
		sb.append("概略: 店の紹介、場所、地図、アクセス、営業時間、定休日、予約、電話番号など\n");
		sb.append("メニュー: 店内で食べられる料理、定食、単品、ドリンク、値段、おすすめなど\n");
		sb.append("通販: お取り寄せ、ネット注文、お土産、自宅用、ギフト、配送、冷凍の牛タン商品など\n");
		sb.append("その他: 上記のどれにも当てはまらない内容\n\n");
		sb.append("【出力ルール】\n");
		sb.append("・「概略」「メニュー」「通販」「その他」のうち、いずれか1語だけを出力すること。\n");
		sb.append("・説明、記号、改行、前置きは一切出力しないこと。\n\n");
		sb.append("【問い合わせ内容】\n");
		sb.append(question);
		return sb.toString();
	}

	/** AIの回答から遷移先ページを決める（想定外の回答はトップページ） */
	private String decidePage(String ans) {
		if (ans == null) {
			return TOP_PAGE;
		}
		String a = ans.trim();
		if (a.contains("概略")) {
			return OVERVIEW_PAGE;
		} else if (a.contains("メニュー")) {
			return MENU_PAGE;
		} else if (a.contains("通販")) {
			return MAILORDER_PAGE;
		}
		// 「その他」およびそれ以外
		return TOP_PAGE;
	}

	private void redirect(HttpServletRequest request, HttpServletResponse response, String page)
			throws IOException {
		response.sendRedirect(request.getContextPath() + "/" + page);
	}
}