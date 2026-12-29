;######################################################################################################
; Stranded II LAN Co-op - Menu UI, Nameplates & Scoreboard
;######################################################################################################

Const Cmenu_coop      = 88
Const Cmenu_coop_host = 89
Const Cmenu_coop_join = 90

Function coop_menu_enter(menu)
	Select menu
		Case Cmenu_coop
			; Nothing special
		Case Cmenu_coop_host
			in_input(0) = coop_name$
			in_input(1) = coop_sv_name$
			in_input(2) = Str(coop_port)
			load_maps(1, 0)
			If in_win_map$ <> "" And coop_world_type = 1 Then
				load_map_header("maps\" + in_win_map$ + ".s2")
			EndIf
		Case Cmenu_coop_join
			in_input(0) = coop_name$
			in_input(1) = coop_target_ip$
			in_input(2) = Str(coop_target_port)
	End Select
End Function

Function coop_menu_draw()
	Select m_menu
		;---------------- Main Co-op Hub
		Case Cmenu_coop
			DrawImage gfx_win, 215, 0
			DrawImage gfx_icons, 236, 5, Cicon_globe
			bmpf_txt(236 + 37, 10, "LAN Co-op (Radmin VPN)")
			DrawImage gfx_winbar, 215, 42

			If gui_button(5, 5, "Host Game") Then menu_set(Cmenu_coop_host)
			If gui_button(5, 55, "Join Game") Then menu_set(Cmenu_coop_join)
			If gui_button(5, set_scry - 50, sm$(131), 1, Cicon_x) Then menu_set(Cmenu_main)

			bmpf_txt(236, 65, "Play Stranded II together over LAN or Radmin VPN!", Cbmpf_green)
			bmpf_txt(236, 95, "1. Both players join the same Radmin VPN network.", Cbmpf_norm)
			bmpf_txt(236, 118, "2. One player clicks 'Host Game' (default port 36963).", Cbmpf_norm)
			bmpf_txt(236, 141, "3. The other clicks 'Join Game' and enters the Host's", Cbmpf_norm)
			bmpf_txt(236, 160, "   Radmin VPN IPv4 address (e.g. 26.x.x.x).", Cbmpf_norm)
			bmpf_txt(236, 195, "In-game controls:", Cbmpf_yellow)
			bmpf_txt(236, 218, "  Enter = Chat    Tab = Player List / Ping", Cbmpf_norm)
			bmpf_txt(236, 240, "  F12   = Disconnect Co-op and return to menu", Cbmpf_norm)
			bmpf_txt(236, 275, "Local test: Host on PC, run 2nd exe & join 127.0.0.1", Cbmpf_tiny)

			If coop_error$ <> "" Then
				Color 60, 0, 0
				Rect 236, 330, 500, 44, 1
				bmpf_txt(248, 344, "Error: " + coop_error$, Cbmpf_red)
			EndIf

			If coop_status$ <> "" Then
				Color 0, 40, 0
				Rect 236, 390, 500, 44, 1
				bmpf_txt(248, 404, coop_status$, Cbmpf_yellow)
			EndIf

			If coop_mode = 2 And coop_connecting = 1 Then
				If gui_button(236, 450, "Cancel") Then coop_disconnect(0)
			EndIf

		;---------------- Host Setup
		Case Cmenu_coop_host
			DrawImage gfx_win, 215, 0
			DrawImage gfx_icons, 236, 5, Cicon_globe
			bmpf_txt(236 + 37, 10, "Host LAN Co-op Game")
			DrawImage gfx_winbar, 215, 42

			If gui_button(5, 5, "Host Game") Then menu_set(Cmenu_coop_host)
			If gui_button(5, 55, "Join Game") Then menu_set(Cmenu_coop_join)
			If gui_button(5, set_scry - 50, sm$(131), 1, Cicon_x) Then menu_set(Cmenu_coop)

			bmpf_txt(236, 65, "Your Name:")
			gui_input(400, 65, 220, 0)

			bmpf_txt(236, 100, "Server Name:")
			gui_input(400, 100, 260, 1)

			bmpf_txt(236, 135, "TCP Port:")
			gui_input(400, 135, 90, 2)

			bmpf_txt(236, 180, "World Mode:", Cbmpf_yellow)
			Local wcol0 = Cbmpf_norm
			If coop_world_type = 0 Then wcol0 = Cbmpf_green
			Local wcol1 = Cbmpf_norm
			If coop_world_type = 1 Then wcol1 = Cbmpf_green
			Local wcol2 = Cbmpf_norm
			If coop_world_type = 2 Then wcol2 = Cbmpf_green
			If gui_button(236, 205, "Random Island") Then coop_world_type = 0
			If gui_button(445, 205, "Select Map") Then
				coop_world_type = 1
				If Not gui_win_map(0, in_win_map$) Then
					If in_win_map$ <> "" Then
						coop_world_path$ = "maps\" + in_win_map$ + ".s2"
						load_map_header(coop_world_path$)
					EndIf
				EndIf
			EndIf
			If gui_button(236, 255, "Adventure") Then
				coop_world_type = 2
				coop_world_path$ = "maps\adventure\map01.s2"
			EndIf

			bmpf_txt(236, 320, "Selected:", Cbmpf_dark)
			Select coop_world_type
				Case 0
					bmpf_txt(330, 320, "Random Survival Island (Recommended!)", wcol0)
				Case 1
					If coop_world_path$ <> "" Then
						bmpf_txt(330, 320, in_win_map$, wcol1)
					Else
						bmpf_txt(330, 320, "No map selected - click Select Map", Cbmpf_red)
					EndIf
				Case 2
					bmpf_txt(330, 320, "Adventure Campaign (Full, with cutscenes!)", wcol2)
			End Select

			If coop_error$ <> "" Then
				bmpf_txt(236, 360, coop_error$, Cbmpf_red)
			EndIf

			If gui_ibutton(742, 542, Cicon_ok, "Start Host") Then
				coop_name$ = coop_sanitize_name$(in_input$(0))
				coop_sv_name$ = Trim(in_input$(1))
				If coop_sv_name$ = "" Then coop_sv_name$ = coop_name$ + "'s Island"
				Local hp = Int(in_input$(2))
				If hp < 1024 Or hp > 65535 Then hp = Ccoop_default_port
				If coop_world_type = 1 And coop_world_path$ = "" Then
					coop_error$ = "Please select a map first!"
				Else
					coop_start_host(hp)
				EndIf
			EndIf

		;---------------- Join Setup
		Case Cmenu_coop_join
			DrawImage gfx_win, 215, 0
			DrawImage gfx_icons, 236, 5, Cicon_globe
			bmpf_txt(236 + 37, 10, "Join LAN Co-op Game")
			DrawImage gfx_winbar, 215, 42

			If gui_button(5, 5, "Host Game") Then menu_set(Cmenu_coop_host)
			If gui_button(5, 55, "Join Game") Then menu_set(Cmenu_coop_join)
			If gui_button(5, set_scry - 50, sm$(131), 1, Cicon_x) Then menu_set(Cmenu_coop)

			bmpf_txt(236, 65, "Your Name:")
			gui_input(400, 65, 220, 0)

			bmpf_txt(236, 105, "Host IP (Radmin):")
			gui_input(400, 105, 220, 1)

			bmpf_txt(236, 145, "TCP Port:")
			gui_input(400, 145, 90, 2)

			bmpf_txt(236, 195, "Tip: Copy your friend's IPv4 address from Radmin VPN", Cbmpf_tiny)
			bmpf_txt(236, 215, "or use 127.0.0.1 to test two windows on the same PC.", Cbmpf_tiny)

			If coop_error$ <> "" Then
				bmpf_txt(236, 260, coop_error$, Cbmpf_red)
			EndIf
			If coop_status$ <> "" Then
				bmpf_txt(236, 290, coop_status$, Cbmpf_yellow)
			EndIf

			If coop_mode = 2 And coop_connecting = 1 Then
				If gui_button(236, 340, "Cancel") Then coop_disconnect(0)
			Else
				If gui_ibutton(742, 542, Cicon_ok, "Connect") Then
					coop_name$ = coop_sanitize_name$(in_input$(0))
					Local jip$ = Trim(in_input$(1))
					Local jp = Int(in_input$(2))
					If jp < 1024 Or jp > 65535 Then jp = Ccoop_default_port
					If coop_valid_ip(jip$) = 0 Then
						coop_error$ = "Please enter a valid IPv4 address!"
					Else
						coop_start_join(jip$, jp)
					EndIf
				EndIf
			EndIf
	End Select
End Function

;############################################ In-Game HUD Overlay

Function coop_render()
	If coop_mode = 0 Then Return

	; F12 quick disconnect
	If KeyHit(88) Then
		coop_disconnect(1)
		Return
	EndIf

	; Top-right tiny status badge
	Local badge$
	If coop_mode = 1 Then
		badge$ = "CO-OP HOST  " + coop_player_count() + "/" + Ccoop_max_players + "  :" + coop_port
	Else
		badge$ = "CO-OP #" + g_player + "  " + coop_client_ping + "ms"
	EndIf
	Local bw = bmpf_len(badge$) + 14
	Color 0, 0, 0
	Rect set_scrx - bw - 8, 8, bw, 20, 1
	bmpf_txt(set_scrx - bw - 1, 10, badge$, Cbmpf_green)

	; 3D Nameplates + HP bars above remote players
	If m_menu = 0 Then
		Local rp.Tcoop_rplayer
		For rp = Each Tcoop_rplayer
			If rp\id <> g_player Then
				If con_unit(rp\id) Then
					Local dist# = EntityDistance(cam, TCunit\h)
					If dist# < 1200.0 Then
						CameraProject cam, EntityX(TCunit\h), EntityY(TCunit\h) + Dunit_colyr#(TCunit\typ) + 18.0, EntityZ(TCunit\h)
						If ProjectedZ() > 0 Then
							Local sx = ProjectedX()
							Local sy = ProjectedY()
							If sx > -50 And sx < set_scrx + 50 And sy > -50 And sy < set_scry + 50 Then
								bmpf_txt_c(sx, sy - 16, rp\name$, Cbmpf_yellow)
								; HP bar
								Local maxhp# = rp\hp_max#
								If maxhp# <= 0 Then maxhp# = 100.0
								Local frac# = rp\hp# / maxhp#
								If frac# < 0 Then frac# = 0
								If frac# > 1 Then frac# = 1
								Color 0, 0, 0
								Rect sx - 21, sy - 1, 42, 6, 1
								If frac# > 0.5 Then
									Color 40, 220, 40
								ElseIf frac# > 0.25 Then
									Color 240, 200, 40
								Else
									Color 230, 40, 40
								EndIf
								Rect sx - 20, sy, Int(40 * frac#), 4, 1
							EndIf
						EndIf
					EndIf
				EndIf
			EndIf
		Next
	EndIf

	; TAB Scoreboard
	If KeyDown(15) Then
		coop_draw_scoreboard()
	EndIf
End Function

Function coop_draw_scoreboard()
	Local wx = (set_scrx - 460) / 2
	Local wy = 110
	Color 20, 24, 28
	Rect wx, wy, 460, 260, 1
	Color 120, 160, 120
	Rect wx, wy, 460, 260, 0

	bmpf_txt(wx + 16, wy + 12, coop_sv_name$, Cbmpf_green)
	bmpf_txt(wx + 16, wy + 32, "Day " + map_day + "  " + zerofill$(map_hour, 2) + ":" + zerofill$(map_minute, 2) + "   Players: " + coop_player_count() + "/" + Ccoop_max_players, Cbmpf_tiny)
	Color 80, 100, 80
	Line wx + 12, wy + 52, wx + 448, wy + 52

	bmpf_txt(wx + 16, wy + 60, "ID", Cbmpf_dark)
	bmpf_txt(wx + 56, wy + 60, "Player", Cbmpf_dark)
	bmpf_txt(wx + 240, wy + 60, "Role", Cbmpf_dark)
	bmpf_txt(wx + 310, wy + 60, "HP", Cbmpf_dark)
	bmpf_txt(wx + 380, wy + 60, "Ping", Cbmpf_dark)

	Local rowy = wy + 82
	; Local player
	bmpf_txt(wx + 16, rowy, "#" + g_player, Cbmpf_yellow)
	bmpf_txt(wx + 56, rowy, coop_name$, Cbmpf_yellow)
	If coop_mode = 1 Then
		bmpf_txt(wx + 240, rowy, "Host", Cbmpf_green)
	Else
		bmpf_txt(wx + 240, rowy, "You", Cbmpf_norm)
	EndIf
	If Handle(g_cplayer) <> 0 Then bmpf_txt(wx + 310, rowy, Int(g_cplayer\health#), Cbmpf_norm)
	If coop_mode = 1 Then
		bmpf_txt(wx + 380, rowy, "-", Cbmpf_norm)
	Else
		bmpf_txt(wx + 380, rowy, coop_client_ping + "ms", Cbmpf_norm)
	EndIf
	rowy = rowy + 22

	; Remote players
	Local rp.Tcoop_rplayer
	For rp = Each Tcoop_rplayer
		If rp\id <> g_player Then
			bmpf_txt(wx + 16, rowy, "#" + rp\id, Cbmpf_norm)
			bmpf_txt(wx + 56, rowy, rp\name$, Cbmpf_norm)
			If rp\id = 1 Then
				bmpf_txt(wx + 240, rowy, "Host", Cbmpf_green)
			Else
				bmpf_txt(wx + 240, rowy, "Client", Cbmpf_norm)
			EndIf
			bmpf_txt(wx + 310, rowy, Int(rp\hp#), Cbmpf_norm)
			Local pingtxt$ = "-"
			If coop_mode = 1 Then
				Local tp.Tcoop_peer = coop_find_peer_by_id(rp\id)
				If tp <> Null Then pingtxt$ = tp\ping + "ms"
			EndIf
			bmpf_txt(wx + 380, rowy, pingtxt$, Cbmpf_norm)
			rowy = rowy + 22
		EndIf
	Next

	bmpf_txt_c(wx + 230, wy + 232, "Press F12 to Disconnect", Cbmpf_tiny)
End Function
