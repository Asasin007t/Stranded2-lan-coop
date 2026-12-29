;######################################################################################################
; Stranded II LAN Co-op - Cutscene, FX, Adventure Map Transition & Credits Sync
;######################################################################################################

; Message IDs (90..109)
Const CMSG_SEQ_BEGIN      = 90   ; H->C: blend(b), skipable(b), elapsed_ms(i)
Const CMSG_SEQ_EVENT      = 91   ; H->C: t(i), event$(str), in[0..5](i), fl[0..5](f), txt0$(str)
Const CMSG_SEQ_END        = 92   ; H->C: (none)
Const CMSG_SEQ_SKIP_REQ   = 93   ; C->H: (none)
Const CMSG_FX_FLASH       = 94   ; H->C: r(b), g(b), b(b), speed(f), alpha(f)
Const CMSG_FX_THUNDER     = 95   ; H->C: (none)
Const CMSG_FX_EXPLOSION   = 96   ; H->C: x(f), y(f), z(f), range(f), dmg(f), style(b)
Const CMSG_FX_MUSIC       = 97   ; H->C: file$(str), vol(f)
Const CMSG_FX_BLUR        = 98   ; H->C: blur(f)
Const CMSG_UNIT_PATH      = 99   ; H->C: unit_id(i), node_id(i)
Const CMSG_UNIT_FREEPATH  = 100  ; H->C: unit_id(i)
Const CMSG_MAP_CHANGE     = 101  ; H->C: map_name$(str)
Const CMSG_CREDITS        = 102  ; H->C: (none)
Const CMSG_UNIT_SETPOS    = 103  ; H->C: unit_id(i), x(f), y(f), z(f)

; Host-side buffered cutscene event for late-joining/transitioning clients
Type Tcoop_seqbuf
	Field t
	Field event$
	Field in[5]
	Field fl#[5]
	Field txt0$
End Type

Global coop_seq_active = 0
Global coop_seq_blend = 0
Global coop_seq_skipable = 0
Global coop_seq_start_ms = 0
Global coop_seq_event_count = 0
Global coop_last_music$ = ""
Global coop_last_music_vol# = 1.0
Global coop_last_blur# = 0.0

; Optional automated Adventure campaign tour test flag (-coop_test_tour)
Global coop_test_tour = 0
Global coop_tour_stage = 0
Global coop_tour_timer = 0
Global coop_tour_waiting = 0

Function coop_seq_clear()
	Local sb.Tcoop_seqbuf
	For sb = Each Tcoop_seqbuf
		Delete sb
	Next
	coop_seq_active = 0
	coop_seq_event_count = 0
End Function

Function coop_seq_on_start()
	If coop_mode <> 1 Then Return
	If m_section <> Csection_game_sp Then Return
	coop_seq_clear()
	coop_seq_active = 1
	coop_seq_blend = seq_blend
	coop_seq_skipable = seq_skipable
	coop_seq_start_ms = seq_start
	coop_seq_event_count = 0
	coop_log("SEQ_START blend=" + seq_blend + " skipable=" + seq_skipable + " suppress=" + coop_suppress)
	If coop_suppress = 0 Then
		coop_msg_begin(CMSG_SEQ_BEGIN)
		coop_w_byte(seq_blend)
		coop_w_byte(seq_skipable)
		coop_w_int(0)
		coop_msg_broadcast(0, 1)
	EndIf
End Function

Function coop_seq_on_event(s.Tseq)
	If coop_mode <> 1 Or s = Null Then Return
	Local sb.Tcoop_seqbuf = New Tcoop_seqbuf
	sb\t = s\t
	sb\event$ = s\event$
	Local i
	For i = 0 To 5
		sb\in[i] = s\in[i]
		sb\fl#[i] = s\fl#[i]
	Next
	sb\txt0$ = s\txt$[0]
	coop_seq_event_count = coop_seq_event_count + 1
	If coop_suppress = 0 Then
		coop_seq_write_event(sb)
		coop_msg_broadcast(0, 1)
	EndIf
End Function

Function coop_seq_write_event(sb.Tcoop_seqbuf)
	coop_msg_begin(CMSG_SEQ_EVENT)
	coop_w_int(sb\t)
	coop_w_str(sb\event$)
	Local i
	For i = 0 To 5
		coop_w_int(sb\in[i])
	Next
	For i = 0 To 5
		coop_w_float(sb\fl#[i])
	Next
	coop_w_str(sb\txt0$)
End Function

Function coop_seq_on_end()
	If coop_mode <> 1 Then Return
	If m_section <> Csection_game_sp Then Return
	If coop_seq_active = 1 Then
		coop_seq_active = 0
		coop_log("SEQ_END suppress=" + coop_suppress)
		If coop_suppress = 0 Then
			coop_msg_begin(CMSG_SEQ_END)
			coop_msg_broadcast(0, 1)
		EndIf
	EndIf
End Function

; Send active cutscene (if any) + active music/blur to a newly-ready client
Function coop_seq_send_active_to(p.Tcoop_peer)
	If coop_mode <> 1 Or p = Null Then Return
	If coop_last_music$ <> "" Then
		coop_msg_begin(CMSG_FX_MUSIC)
		coop_w_str(coop_last_music$)
		coop_w_float(coop_last_music_vol#)
		coop_msg_send(p)
	EndIf
	If coop_last_blur# > 0.0 Then
		coop_msg_begin(CMSG_FX_BLUR)
		coop_w_float(coop_last_blur#)
		coop_msg_send(p)
	EndIf
	If coop_seq_active = 1 And coop_seq_event_count > 0 Then
		Local elapsed = MilliSecs() - coop_seq_start_ms
		If elapsed < 0 Then elapsed = 0
		coop_msg_begin(CMSG_SEQ_BEGIN)
		coop_w_byte(coop_seq_blend)
		coop_w_byte(coop_seq_skipable)
		coop_w_int(elapsed)
		coop_msg_send(p)
		Local sb.Tcoop_seqbuf
		For sb = Each Tcoop_seqbuf
			coop_seq_write_event(sb)
			coop_msg_send(p)
		Next
		coop_log("Sent active cutscene (" + coop_seq_event_count + " events, elapsed=" + elapsed + "ms) to peer #" + p\player_id)
	EndIf
End Function

Function coop_req_seq_skip()
	If coop_mode <> 2 Then Return
	coop_log("Requesting host to skip cutscene")
	coop_msg_begin(CMSG_SEQ_SKIP_REQ)
	coop_msg_send(coop_server_peer)
End Function

Function coop_bcast_fx_flash(r, g, b, spd#, alpha#)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_FX_FLASH)
	coop_w_byte(r)
	coop_w_byte(g)
	coop_w_byte(b)
	coop_w_float(spd#)
	coop_w_float(alpha#)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_fx_thunder()
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_FX_THUNDER)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_fx_explosion(x#, y#, z#, rng#, dmg#, style)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_FX_EXPLOSION)
	coop_w_float(x#)
	coop_w_float(y#)
	coop_w_float(z#)
	coop_w_float(rng#)
	coop_w_float(dmg#)
	coop_w_byte(style)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_fx_music(file$, vol#)
	If coop_mode <> 1 Then Return
	coop_last_music$ = file$
	coop_last_music_vol# = vol#
	If coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_FX_MUSIC)
	coop_w_str(file$)
	coop_w_float(vol#)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_fx_blur(val#)
	If coop_mode <> 1 Then Return
	coop_last_blur# = val#
	If coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_FX_BLUR)
	coop_w_float(val#)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_unit_path(unitid, nodeid)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_UNIT_PATH)
	coop_w_int(unitid)
	coop_w_int(nodeid)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_unit_freepath(unitid)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_UNIT_FREEPATH)
	coop_w_int(unitid)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_unit_setpos(unitid, x#, y#, z#)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	If unitid < 100 Then Return
	coop_msg_begin(CMSG_UNIT_SETPOS)
	coop_w_int(unitid)
	coop_w_float(x#)
	coop_w_float(y#)
	coop_w_float(z#)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_credits()
	If coop_mode <> 1 Then Return
	coop_seq_clear()
	coop_log("CREDITS broadcast to all clients")
	coop_msg_begin(CMSG_CREDITS)
	coop_msg_broadcast(0, 1)
End Function

; Called on Host right after loadmap executes in cull.bb (Case 5)
Function coop_host_after_loadmap(map_path$)
	If coop_mode <> 1 Then Return
	coop_log("MAP_CHANGE -> " + map_path$ + " (obj_ser=" + object_serial + " unit_ser=" + unit_serial + " item_ser=" + item_serial + " seq_active=" + coop_seq_active + " seq_events=" + coop_seq_event_count + ")")
	; Reset stale interpolation trackers
	Local rp.Tcoop_rplayer
	For rp = Each Tcoop_rplayer
		Delete rp
	Next
	Local ns.Tcoop_npc_sent
	For ns = Each Tcoop_npc_sent
		Delete ns
	Next
	; Inform all connected peers and stream new live map snapshot!
	Local p.Tcoop_peer
	For p = Each Tcoop_peer
		If p\player_id > 0 And p\stream <> 0 Then
			p\state = 0
			If p\map_stream <> 0 Then
				CloseFile p\map_stream
				p\map_stream = 0
			EndIf
			coop_msg_begin(CMSG_MAP_CHANGE)
			coop_w_str(map_name$)
			coop_msg_send(p)
			coop_host_begin_map_send(p)
		EndIf
	Next
End Function

;############################################ Optional Start-to-Finish Adventure Tour Test (-coop_test_tour)

Function coop_tour_update()
	If coop_mode <> 1 Or coop_test_tour = 0 Then Return
	; Wait until at least one peer is READY
	Local ready = 0
	Local p.Tcoop_peer
	For p = Each Tcoop_peer
		If p\state = 2 Then ready = ready + 1
	Next
	If ready = 0 Then Return
	If coop_tour_timer = 0 Then
		coop_tour_timer = MilliSecs()
		Return
	EndIf
	If MilliSecs() - coop_tour_timer < 2500 Then Return
	coop_tour_timer = MilliSecs()

	Select coop_tour_stage
		Case 0
			coop_log("TOUR stage 0: skipping map01 intro cutscene -> expecting map02 transition")
			coop_tour_stage = 1
			For Tseq.Tseq = Each Tseq
				Delete Tseq
			Next
			seq_end()
			parse_globalevent("skipsequence", "tour test skip")
		Case 1
			coop_log("TOUR stage 1: map02 ready -> loading map03")
			coop_tour_stage = 2
			coop_tour_load("maps\adventure\map03.s2")
		Case 2
			coop_log("TOUR stage 2: map03 ready -> loading map04")
			coop_tour_stage = 3
			coop_tour_load("maps\adventure\map04.s2")
		Case 3
			coop_log("TOUR stage 3: map04 ready -> loading map05")
			coop_tour_stage = 4
			coop_tour_load("maps\adventure\map05.s2")
		Case 4
			coop_log("TOUR stage 4: map05 ready -> loading map06")
			coop_tour_stage = 5
			coop_tour_load("maps\adventure\map06.s2")
		Case 5
			coop_log("TOUR stage 5: map06 ready -> loading map07")
			coop_tour_stage = 6
			coop_tour_load("maps\adventure\map07.s2")
		Case 6
			coop_log("TOUR stage 6: map07 ready -> triggering ending credits!")
			coop_tour_stage = 7
			coop_bcast_credits()
			menu_start()
			menu_set(Cmenu_credits, 0)
			coop_log("TOUR COMPLETE: entered Cmenu_credits!")
	End Select
End Function

Function coop_tour_load(path$)
	coop_seq_clear()
	coop_last_music$ = ""
	coop_last_blur# = 0.0
	coop_suppress = 1
	m_section = Csection_game_sp
	Local ok = load_map(path$, "")
	coop_suppress = 0
	If ok Then
		coop_host_after_loadmap(path$)
	Else
		coop_log("ERROR TOUR failed to load " + path$)
	EndIf
End Function

;############################################ Incoming Message Handler for Cutscenes & Transitions

Function coop_seq_handle_msg(peer.Tcoop_peer, msgid)
	Select msgid
		Case CMSG_SEQ_BEGIN
			If coop_mode <> 2 Then Return
			Local sblend = coop_r_byte()
			Local sskip = coop_r_byte()
			Local selapsed = coop_r_int()
			; Reset sequence state identically to seq_start()
			coop_suppress = 1
			seq_blend = sblend
			seq_skipable = sskip
			seq_cpoint = 0
			seq_cpoint_class = 0
			seq_cpoint_id = 0
			Dim seq_msg$(2, 1)
			seq_tmod = 1
			seq_tabs = 1
			seq_tlast = 0
			seq_cls = 0
			seq_cstart = 0
			seq_cend = 0
			seq_cstartt = 0
			seq_cendt = 0
			seq_hideplayer = 1
			seq_flw_class = 0
			If seq_img <> 0 Then FreeImage seq_img : seq_img = 0
			Local old_s.Tseq
			For old_s = Each Tseq
				Delete old_s
			Next
			p_kill2d()
			If m_section = Csection_game_sp Then m_menu = Cmenu_if_movie
			seq_start = MilliSecs() - selapsed
			coop_suppress = 0
			coop_log("SEQ_BEGIN blend=" + sblend + " skip=" + sskip + " elapsed=" + selapsed + "ms")

		Case CMSG_SEQ_EVENT
			If coop_mode <> 2 Then Return
			Local ns.Tseq = New Tseq
			ns\t = coop_r_int()
			ns\event$ = coop_r_str$()
			Local i
			For i = 0 To 5
				ns\in[i] = coop_r_int()
			Next
			For i = 0 To 5
				ns\fl#[i] = coop_r_float#()
			Next
			ns\txt$[0] = coop_r_str$()
			; Skip script/event execution on client (host executes and broadcasts FX/map changes!)
			If ns\event$ = "event" Or ns\event$ = "script" Then
				Delete ns
			Else
				coop_log("SEQ_EVENT t=" + ns\t + " ev=" + ns\event$)
			EndIf

		Case CMSG_SEQ_END
			If coop_mode <> 2 Then Return
			Local ds.Tseq
			For ds = Each Tseq
				Delete ds
			Next
			coop_suppress = 1
			seq_end()
			coop_suppress = 0
			coop_log("SEQ_END received")

		Case CMSG_SEQ_SKIP_REQ
			If coop_mode <> 1 Then Return
			If m_menu = Cmenu_if_movie And seq_skipable = 1 Then
				coop_log("Peer #" + peer\player_id + " skipped cutscene -> broadcasting SEQ_END & skipsequence")
				Local hs.Tseq
				For hs = Each Tseq
					Delete hs
				Next
				seq_end()
				parse_globalevent("skipsequence", "sequence skipped by coop peer")
			EndIf

		Case CMSG_FX_FLASH
			If coop_mode <> 2 Then Return
			Local fr = coop_r_byte()
			Local fg = coop_r_byte()
			Local fb = coop_r_byte()
			Local fspd# = coop_r_float#()
			Local fa# = coop_r_float#()
			p_add(0, 0, 0, Cp_flash, fspd#, fa#)
			EntityColor TCp\h, fr, fg, fb

		Case CMSG_FX_THUNDER
			If coop_mode <> 2 Then Return
			sfx sfx_thunder(Rand(0, 2))
			p_add(0, 0, 0, Cp_flash, Rnd(0.1, 0.3), Rnd(1))
			EntityColor TCp\h, 255, 255, 255
			EntityBlend TCp\h, 3

		Case CMSG_FX_EXPLOSION
			If coop_mode <> 2 Then Return
			Local ex# = coop_r_float#()
			Local ey# = coop_r_float#()
			Local ez# = coop_r_float#()
			Local erng# = coop_r_float#()
			Local edmg# = coop_r_float#()
			Local estyle = coop_r_byte()
			coop_suppress = 1
			; Visual-only explosion on client (host applies real damage!)
			game_explosion(ex#, ey#, ez#, erng#, 0, estyle)
			coop_suppress = 0

		Case CMSG_FX_MUSIC
			If coop_mode <> 2 Then Return
			Local mf$ = coop_r_str$()
			Local mv# = coop_r_float#()
			If mf$ <> "" Then
				sfx_music(mf$, mv#)
			EndIf

		Case CMSG_FX_BLUR
			If coop_mode <> 2 Then Return
			in_scriptblur# = coop_r_float#()

		Case CMSG_UNIT_PATH
			If coop_mode <> 2 Then Return
			Local upid = coop_r_int()
			Local unode = coop_r_int()
			Local has_up = 0
			Local utp.Tup
			For utp = Each Tup
				If utp\unit = upid Then has_up = 1 : Exit
			Next
			If has_up = 0 Then up_setup(upid)
			up_addnode(upid, unode)

		Case CMSG_UNIT_FREEPATH
			If coop_mode <> 2 Then Return
			Local fupid = coop_r_int()
			up_free(fupid)

		Case CMSG_UNIT_SETPOS
			If coop_mode <> 2 Then Return
			Local suid = coop_r_int()
			Local sux# = coop_r_float#()
			Local suy# = coop_r_float#()
			Local suz# = coop_r_float#()
			If con_unit(suid) Then
				pos_unit(TCunit, sux#, suy#, suz#)
			EndIf

		Case CMSG_MAP_CHANGE
			If coop_mode <> 2 Then Return
			Local nm$ = coop_r_str$()
			coop_log("MAP_CHANGE received -> " + nm$)
			coop_status$ = "Host moving to " + nm$ + "..."
			Local dds.Tseq
			For dds = Each Tseq
				Delete dds
			Next
			seq_end()
			coop_clear_sync_types()

		Case CMSG_CREDITS
			If coop_mode <> 2 Then Return
			coop_log("CREDITS received! Entering Cmenu_credits")
			Local cds.Tseq
			For cds = Each Tseq
				Delete cds
			Next
			seq_end()
			menu_start()
			menu_set(Cmenu_credits, 0)
	End Select
End Function
