package listener;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import util.DbBootstrap;
import util.InitialDataSeeder;

@WebListener
public class AppBootstrapListener implements ServletContextListener {

	@Override
	public void contextInitialized(ServletContextEvent sce) {
		System.out.println(">>> listener called: " + getClass().getName());

		DbBootstrap.init(); // テーブル作成
		InitialDataSeeder.seedIfNeeded(); // 初期データ投入（初回のみ）
	}
}
