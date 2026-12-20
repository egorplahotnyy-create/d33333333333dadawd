package dev.visualclient;

import java.util.List;

/** Список обновлений для вкладки Changelog в меню. Новые версии добавляются сверху. */
public final class Changelog {
    public record Entry(String version, String date, List<String> lines) {}

    public static final List<Entry> ENTRIES = List.of(
            new Entry("1.2", "последнее обновление", List.of(
                    "+ ViewModel (Visual): положение рук по трём осям, ПКМ - ось, - и + или колесо - значение, .vm x y z",
                    "+ Hands3D (Visual): объёмные руки: перспектива, инерция при ходьбе и прыжке, 3 уровня силы",
                    "* HUD стал реалистичнее: тень, стеклянный блик, контур, цвет FPS и Ping по качеству")),
            new Entry("1.1", "",  List.of(
                    "+ Вкладка Changelog в меню: здесь список обновлений",
                    "+ Обновлено оформление меню",
                    "+ Noslow, Noweb, Nodelay во вкладке Combat",
                    "+ gm1: визуальный креатив, двойной прыжок включает полёт",
                    "+ ESP: ник, донат, HP и броня над игроками",
                    "* Tallik: точнее считает урон от кристаллов и TNT",
                    "* Criti и Zeroox больше не двигают камеру")),
            new Entry("1.0", "первый выпуск", List.of(
                    "+ Меню на правый Shift, бинды на функции",
                    "+ HUD: Watermark, FPS, Ping, Coords, KeyBinds, ArrayList",
                    "+ TargetHUD, Trajectory, SwingAnim, GPS",
                    "+ Tallik, ClickPearl, ElytraHelp, Zoom, Fullbright",
                    "+ Экран загрузки и анимация Welcome",
                    "+ Streamer, DropAll, ItemScroller, .bindcom"))
    );

    private Changelog() {}
}
