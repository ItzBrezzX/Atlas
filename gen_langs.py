import os
KEYS = ["prefix","alert-format","verbose-format","alerts-on","alerts-off","verbose-on","verbose-off","no-permission","player-not-found","console-target","reload-done","unknown-command","unknown-check","check-disabled","reset-done","frozen","unfrozen","freeze-notice","testalert-sent","cps","violations-line","no-logs","kick-message","brand-format","brand-kick","punishment-broadcast"]
T = {
 "en": ["<gradient:#ff1a1a:#aa0000><bold>ATLAS</bold></gradient>","%prefix% <gray>»</gray> <white>%player%</white> <gray>failed</gray> <gold>%check_name%</gold> <dark_gray>[<gold>%vl%vl</gold>]</dark_gray> <dark_gray>[<gold>%verbose%</gold>]</dark_gray>","%prefix% %player% %check_name% vl:%vl% %verbose%","Alerts <green>enabled</green>.","Alerts <red>disabled</red>.","Verbose <green>enabled</green>.","Verbose <red>disabled</red>.","No permission.","Player offline or exempt.","Console must specify target.","Configuration reloaded.","Unknown command.","Unknown check.","Check toggled.","Violations reset.","Froze %player%.","Unfroze %player%.","You have been frozen by staff.","Test alert sent.","%player% CPS: %cps%","» %check% vl: %vl%","No logs for %player%.","Disconnected by Atlas: invalid packets.","<green>+</green> %player%: <green>%brand%</green>","Client not permitted: %brand%","%player% punished for %check%."],
 "id": ["<gradient:#ff1a1a:#aa0000><bold>ATLAS</bold></gradient>","%prefix% <gray>»</gray> <white>%player%</white> <gray>gagal</gray> <gold>%check_name%</gold> <dark_gray>[<gold>%vl%vl</gold>]</dark_gray>","%prefix% %player% %check_name% vl:%vl% %verbose%","Alert <green>aktif</green>.","Alert <red>nonaktif</red>.","Verbose <green>aktif</green>.","Verbose <red>nonaktif</red>.","Tidak punya izin.","Player offline/exempt.","Console harus sebut target.","Konfigurasi dimuat ulang.","Perintah tidak dikenal.","Check tidak dikenal.","Check di-toggle.","Violations direset.","Membekukan %player%.","Mencairkan %player%.","Kamu dibekukan staff.","Test alert terkirim.","%player% CPS: %cps%","» %check% vl: %vl%","Tidak ada log %player%.","Terputus oleh Atlas: packet invalid.","<green>+</green> %player%: <green>%brand%</green>","Klien tidak diizinkan: %brand%","%player% dihukum karena %check%."],
}
# remaining languages: copy EN then override core strings
OVR = {
 "es": {"alerts-on":"Alertas activadas.","alerts-off":"Alertas desactivadas.","no-permission":"Sin permiso.","player-not-found":"Jugador desconectado.","reload-done":"Configuración recargada.","kick-message":"Desconectado por Atlas: paquetes inválidos.","freeze-notice":"Congelado por el staff."},
 "de": {"alerts-on":"Alarme aktiviert.","alerts-off":"Alarme deaktiviert.","no-permission":"Keine Berechtigung.","player-not-found":"Spieler offline.","reload-done":"Konfiguration neu geladen.","kick-message":"Von Atlas getrennt: ungültige Pakete.","freeze-notice":"Vom Team eingefroren."},
 "fr": {"alerts-on":"Alertes activées.","alerts-off":"Alertes désactivées.","no-permission":"Pas de permission.","player-not-found":"Joueur hors ligne.","reload-done":"Configuration rechargée.","kick-message":"Déconnecté par Atlas : paquets invalides.","freeze-notice":"Gelé par le staff."},
 "pt": {"alerts-on":"Alertas ativados.","alerts-off":"Alertas desativados.","no-permission":"Sem permissão.","player-not-found":"Jogador offline.","reload-done":"Configuração recarregada.","kick-message":"Desconectado pelo Atlas: pacotes inválidos.","freeze-notice":"Congelado pela staff."},
 "ru": {"alerts-on":"Оповещения включены.","alerts-off":"Оповещения выключены.","no-permission":"Нет прав.","player-not-found":"Игрок оффлайн.","reload-done":"Конфигурация перезагружена.","kick-message":"Отключено Atlas: неверные пакеты.","freeze-notice":"Вы заморожены стаффом."},
 "zh": {"alerts-on":"警报已开启。","alerts-off":"警报已关闭。","no-permission":"没有权限。","player-not-found":"玩家不在线。","reload-done":"配置已重载。","kick-message":"被Atlas断开：无效数据包。","freeze-notice":"你被管理员冻结了。"},
 "ja": {"alerts-on":"アラート有効。","alerts-off":"アラート無効。","no-permission":"権限がありません。","player-not-found":"プレイヤーがオフライン。","reload-done":"設定を再読込。","kick-message":"Atlasにより切断：不正パケット。","freeze-notice":"スタッフにより凍結。"},
 "tr": {"alerts-on":"Uyarılar açık.","alerts-off":"Uyarılar kapalı.","no-permission":"İznin yok.","player-not-found":"Oyuncu çevrimdışı.","reload-done":"Yapılandırma yenilendi.","kick-message":"Atlas tarafından atıldı: geçersiz paket.","freeze-notice":"Yetkili tarafından donduruldun."},
 "pl": {"alerts-on":"Alerty włączone.","alerts-off":"Alerty wyłączone.","no-permission":"Brak uprawnień.","player-not-found":"Gracz offline.","reload-done":"Konfiguracja przeładowana.","kick-message":"Rozłączono przez Atlas: nieprawidłowe pakiety.","freeze-notice":"Zamrożony przez staff."},
 "vi": {"alerts-on":"Đã bật cảnh báo.","alerts-off":"Đã tắt cảnh báo.","no-permission":"Không có quyền.","player-not-found":"Người chơi offline.","reload-done":"Đã tải lại cấu hình.","kick-message":"Bị Atlas ngắt: gói tin không hợp lệ.","freeze-notice":"Bạn bị staff đóng băng."},
}
os.makedirs("src/main/resources/lang", exist_ok=True)
for lang in ["en","id","es","de","fr","pt","ru","zh","ja","tr","pl","vi"]:
    base = dict(zip(KEYS, T["en"]))
    if lang=="id": base = dict(zip(KEYS, T["id"]))
    if lang in OVR: base.update(OVR[lang])
    # help/profile/connection/alert-hover lists
    base["help"] = ["<gradient:#ff1a1a:#aa0000><bold>ATLAS</bold></gradient> <gray>by KingBrezz</gray>","<aqua>/atlas alerts|verbose</aqua>","<aqua>/atlas profile|violations|cps|connection <p></aqua>","<aqua>/atlas logs <p> [page] | top</aqua>","<aqua>/atlas freeze|knockback|rotate|shuffle|ban <p></aqua>","<aqua>/atlas checks|enablecheck|disablecheck|reset|reload|testalert</aqua>","<aqua>/atlas jday|codex|spectate|debug</aqua>"]
    base["profile"] = ["<aqua>%player%</aqua> profile","<gray>Ping:</gray> %ping%ms","<gray>Version:</gray> %version% [%brand%]","<gray>CPS:</gray> %cps% <gray>Sens:</gray> %sensitivity%","<gray>Total VL:</gray> <gold>%total%</gold>"]
    base["connection"] = ["<aqua>%player%</aqua> connection","<gray>Ping:</gray> %ping%ms","<gray>Version:</gray> %version% [%brand%]","<gray>Last packet:</gray> %last-packet%ms ago"]
    base["alert-hover"] = ["<aqua>%player%</aqua>","<gray>Check:</gray> %check_name% (%description%)","<gray>VL:</gray> %vl%/%max-vl% <gray>Ping:</gray> %ping%ms <gray>TPS:</gray> %tps%","<gray>Client:</gray> %version% [%brand%]","<green>Click to teleport</green>"]
    with open(f"src/main/resources/lang/messages_{lang}.yml","w",encoding="utf-8") as f:
        for k,v in base.items():
            if isinstance(v,list):
                f.write(k+":\n")
                for item in v: f.write("  - '"+item.replace("'","''")+"'\n")
            else:
                f.write(k+": '"+str(v).replace("'","''")+"'\n")
print("12 language packs generated")
