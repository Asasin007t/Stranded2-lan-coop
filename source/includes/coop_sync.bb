;######################################################################################################
; Stranded II LAN Co-op - Protocol, World Sync, RPCs & Interpolation
;######################################################################################################

; Message IDs
Const CMSG_HELLO          = 1   ; C->H: ver(s), name(str)
Const CMSG_WELCOME        = 2   ; H->C: my_id(b), sv_name(str), map_name(str), day(i), hour(b), min(b), weather(b), freeze(b)
Const CMSG_DENY           = 3   ; H->C: reason(str)
Const CMSG_MAP_START      = 4   ; H->C: total_size(i)
Const CMSG_MAP_CHUNK      = 5   ; H->C: count(s), bytes...
Const CMSG_MAP_END        = 6   ; H->C: spawn_x(f), spawn_y(f), spawn_z(f), spawn_yaw(f), obj_ser(i), unit_ser(i), item_ser(i)
Const CMSG_JOIN_DONE      = 7   ; C->H: ready!

Const CMSG_PING           = 8   ; H<->C: stamp(i)
Const CMSG_PONG           = 9   ; H<->C: stamp(i)

Const CMSG_PLAYER_SPAWN   = 10  ; H->C: id(b), name(str), x(f), y(f), z(f), yaw(f), hp(f), hp_max(f)
Const CMSG_PLAYER_LEAVE   = 11  ; H->C: id(b), name(str)
Const CMSG_PLAYER_POS     = 12  ; B: id(b), x(f), y(f), z(f), pitch(f), yaw(f), hp(f), hp_max(f), weapon(s), drive_id(i), flags(b)
Const CMSG_PLAYER_ATTACK  = 13  ; B: id(b), weapon(s)
Const CMSG_PLAYER_DAMAGE  = 14  ; H->C: damage(f), kill(b)
Const CMSG_PRO_ADD        = 15  ; B: sender_id(b), ammo_typ(s), pitch(f), yaw(f), x(f), y(f), z(f)

Const CMSG_TIME           = 20  ; H->C: day(i), hour(b), min(b), weather(b), freeze(b)
Const CMSG_CHANGEDAY      = 21  ; H->C: day(i), weather(b)

Const CMSG_OBJ_ADD        = 30  ; H->C: id(i), typ(s), x(f), y(f), z(f), yaw(f), hp(f), hp_max(f), daytimer(i), alpha(f)
Const CMSG_OBJ_FREE       = 31  ; H->C: id(i)
Const CMSG_OBJ_HP         = 32  ; H->C: id(i), hp(f)

Const CMSG_UNIT_ADD       = 35  ; H->C: id(i), typ(s), x(f), y(f), z(f), yaw(f), hp(f), hp_max(f)
Const CMSG_UNIT_FREE      = 36  ; H->C: id(i)
Const CMSG_UNIT_HP        = 37  ; H->C: id(i), hp(f), hp_max(f)
Const CMSG_UNIT_KILL      = 38  ; H->C: id(i)
Const CMSG_UNIT_POS       = 39  ; H->C: count(s), [id(i), x(f), y(f), z(f), yaw(f), ani(s), hp(f)]...

Const CMSG_ITEM_ADD       = 40  ; H->C: id(i), typ(s), x(f), y(f), z(f), count(i)
Const CMSG_ITEM_FREE      = 41  ; H->C: id(i), count(i)
Const CMSG_ITEM_COUNT     = 42  ; H->C: id(i), count(i)
Const CMSG_ITEM_POS       = 43  ; H->C: id(i), x(f), y(f), z(f)
Const CMSG_ITEM_STORE_OBJ = 44  ; H->C: id(i), typ(s), count(i), obj_id(i), parent_mode(b), x(f), y(f), z(f)
Const CMSG_GIVE_ITEM      = 45  ; H->C: typ(s), count(i)

Const CMSG_STATE_SET      = 48  ; H->C: typ(s), pclass(b), pid(i), val(i), val_f(f)
Const CMSG_STATE_FREE     = 49  ; H->C: typ(s), pclass(b), pid(i)

; Client -> Host Requests
Const CMSG_REQ_PICKUP     = 60  ; C->H: item_id(i)
Const CMSG_REQ_DROP       = 61  ; C->H: typ(s), count(i), x(f), y(f), z(f)
Const CMSG_REQ_DMG_OBJ    = 62  ; C->H: obj_id(i), dmg(f), kill(b), pick(b), px(f), py(f), pz(f)
Const CMSG_REQ_DMG_UNIT   = 63  ; C->H: unit_id(i), dmg(f), kill(b), pick(b), px(f), py(f), pz(f)
Const CMSG_REQ_DMG_ITEM   = 64  ; C->H: item_id(i), dmg(f), kill(b)
Const CMSG_REQ_BUILDPLACE = 65  ; C->H: x(f), z(f), yaw(f), typ(s)
Const CMSG_REQ_BUILD_ADD  = 66  ; C->H: obj_id(i), item_typ(s)
Const CMSG_REQ_STORE_OBJ  = 67  ; C->H: obj_id(i), item_typ(s), count(i)
Const CMSG_REQ_TAKE_OBJ   = 68  ; C->H: obj_id(i), item_id(i), count(i)
Const CMSG_REQ_SLEEP      = 69  ; C->H: (none)

; Chat / Notifications
Const CMSG_CHAT           = 80  ; B: sender_id(b), text(str)
Const CMSG_SYS_MSG        = 81  ; H->C: text(str), color(b)

; Smoothed remote player avatar state
Type Tcoop_rplayer
	Field id
	Field name$
	Field tx#, ty#, tz#
	Field tpitch#, tyaw#
	Field hp#, hp_max#
	Field weapon
	Field drive_id
	Field flags				; bit0=moving, bit1=swim, bit2=dead
	Field last_atk_ms
	Field anim_state		; 0=idle, 1=move, 2=swim, 3=die
	Field last_update
End Type

; Smoothed remote NPC state (clients only)
Type Tcoop_runit
	Field id
	Field tx#, ty#, tz#
	Field tyaw#
	Field ani
	Field hp#
	Field last_update
End Type

; Host NPC dirty-tracking state
Type Tcoop_npc_sent
	Field id
	Field lx#, ly#, lz#, lyaw#
	Field lani
	Field lhp#
	Field last_sent
End Type

; Global Co-op State
Global coop_mode = 0              ; 0=SP, 1=Host, 2=Client
Global coop_suppress = 0          ; 1=suppress outbound hooks while applying remote/snapshot state
Global coop_server = 0            ; Host TCP server handle
Global coop_server_peer.Tcoop_peer = Null
Global coop_port = Ccoop_default_port
Global coop_name$ = "Survivor"
Global coop_sv_name$ = "Stranded II Co-op"
Global coop_target_ip$ = "127.0.0.1"
Global coop_target_port = Ccoop_default_port
Global coop_my_id = 1
Global coop_local_item_serial = 1000000
Global coop_status$ = ""
Global coop_error$ = ""
Global coop_connecting = 0
Global coop_map_rx_stream = 0
Global coop_map_rx_total = 0
Global coop_map_rx_got = 0
Global coop_map_rx_path$ = ""
Global coop_map_tmp_bank = 0
Global coop_pending_spawn_x# = 0
Global coop_pending_spawn_y# = 0
Global coop_pending_spawn_z# = 0
Global coop_pending_spawn_yaw# = 0
Global coop_pending_host_name$ = "Host"
Global coop_last_pos_send = 0
Global coop_last_npc_send = 0
Global coop_last_time_send = 0
Global coop_last_ping_send = 0
Global coop_last_move_x# = 0
Global coop_last_move_z# = 0
Global coop_last_pickup_req = 0
Global coop_client_ping = 0
Global coop_build_hit_sent = 0
Global coop_world_type = 0        ; 0=random, 1=map, 2=adventure, 3=savegame
Global coop_world_path$ = ""
Global coop_logged_first_pos = 0
Global coop_logged_first_npc = 0
Global coop_logged_first_time = 0
Global coop_logged_first_pong = 0
Global coop_auto_host = 0
Global coop_auto_join$ = ""

;############################################ Helpers

Function coop_clear_sync_types()
	Local rp.Tcoop_rplayer
	For rp = Each Tcoop_rplayer
		Delete rp
	Next
	Local ru.Tcoop_runit
	For ru = Each Tcoop_runit
		Delete ru
	Next
	Local ns.Tcoop_npc_sent
	For ns = Each Tcoop_npc_sent
		Delete ns
	Next
End Function

Function coop_get_rplayer.Tcoop_rplayer(id)
	Local rp.Tcoop_rplayer
	For rp = Each Tcoop_rplayer
		If rp\id = id Then Return rp
	Next
	rp = New Tcoop_rplayer
	rp\id = id
	rp\name$ = "Player " + id
	rp\hp# = 100
	rp\hp_max# = 100
	rp\last_update = MilliSecs()
	Return rp
End Function

Function coop_remove_rplayer(id)
	Local rp.Tcoop_rplayer
	For rp = Each Tcoop_rplayer
		If rp\id = id Then Delete rp
	Next
End Function

Function coop_get_runit.Tcoop_runit(id)
	Local ru.Tcoop_runit
	For ru = Each Tcoop_runit
		If ru\id = id Then Return ru
	Next
	ru = New Tcoop_runit
	ru\id = id
	ru\last_update = MilliSecs()
	Return ru
End Function

Function coop_player_count()
	If coop_mode = 0 Then Return 1
	If coop_mode = 1 Then
		Local c = 1
		Local p.Tcoop_peer
		For p = Each Tcoop_peer
			If p\player_id > 0 Then c = c + 1
		Next
		Return c
	EndIf
	Local c2 = 1
	Local rp.Tcoop_rplayer
	For rp = Each Tcoop_rplayer
		If rp\id <> g_player Then c2 = c2 + 1
	Next
	Return c2
End Function

Function coop_alloc_local_item_id()
	coop_local_item_serial = coop_local_item_serial + 1
	Return coop_local_item_serial
End Function

Function coop_alloc_player_id()
	Local id
	For id = 2 To 99
		Local used = 0
		Local p.Tcoop_peer
		For p = Each Tcoop_peer
			If p\player_id = id Then used = 1 : Exit
		Next
		If used = 0 Then
			Local u.Tunit
			For u = Each Tunit
				If u\id = id Then used = 1 : Exit
			Next
		EndIf
		If used = 0 Then Return id
	Next
	Return 0
End Function

Function coop_sanitize_name$(s$)
	s$ = Trim(s$)
	If Len(s$) > 16 Then s$ = Left(s$, 16)
	If s$ = "" Then s$ = "Survivor"
	Return s$
End Function

Function coop_ensure_saves_dir$()
	Local d$ = "saves"
	If FileType(d$) <> 2 Then CreateDir d$
	Return d$
End Function

; Check if an entity handle is within dist of ANY connected player (host AI/sync helper)
Function coop_near_any_player(h, maxdist#)
	If h = 0 Then Return 0
	If Handle(g_cplayer) <> 0 Then
		If EntityDistance(h, g_cplayer\h) <= maxdist# Then Return 1
	EndIf
	If coop_mode = 1 Then
		Local p.Tcoop_peer
		For p = Each Tcoop_peer
			If p\state = 2 And p\player_id > 0 Then
				Local u.Tunit
				For u = Each Tunit
					If u\id = p\player_id Then
						If EntityDistance(h, u\h) <= maxdist# Then Return 1
						Exit
					EndIf
				Next
			EndIf
		Next
	EndIf
	Return 0
End Function

; Shortest angular delta (-180..180)
Function coop_angle_diff#(target#, current#)
	Local d# = (target# - current#) Mod 360.0
	If d# > 180.0 Then d# = d# - 360.0
	If d# < -180.0 Then d# = d# + 360.0
	Return d#
End Function

;############################################ Start / Stop Host & Client

Function coop_start_host(port)
	coop_disconnect(0)
	coop_net_init()
	coop_port = port
	If coop_port < 1024 Or coop_port > 65535 Then coop_port = Ccoop_default_port
	coop_name$ = coop_sanitize_name$(coop_name$)
	coop_error$ = ""
	coop_status$ = "Starting host on port " + coop_port + "..."

	coop_server = CreateTCPServer(coop_port)
	If coop_server = 0 Then
		coop_error$ = "Failed to open TCP port " + coop_port + " (already in use?)"
		coop_status$ = ""
		coop_log("ERROR: " + coop_error$)
		Return 0
	EndIf

	coop_mode = 1
	coop_my_id = 1
	coop_suppress = 0
	coop_clear_sync_types()
	If coop_map_tmp_bank = 0 Then coop_map_tmp_bank = CreateBank(Ccoop_map_chunk)

	; Load selected world (must set Csection_game_sp BEFORE load_map so player spawns!)
	coop_seq_clear()
	coop_last_music$ = ""
	coop_last_blur# = 0.0
	coop_suppress = 1
	m_section = Csection_game_sp
	Local ok = 0
	Select coop_world_type
		Case 0
			in_opt(3) = 3
			in_opt(4) = 0
			in_opt(5) = 1
			load_randommap(1)
			randommapcreate()
			map_name$ = "Random Island"
			ok = 1
		Case 1
			If coop_world_path$ <> "" Then
				ok = load_map(coop_world_path$, "")
			EndIf
		Case 2
			ok = load_map("maps\adventure\map01.s2", "")
		Case 3
			If coop_world_path$ <> "" Then
				ok = load_map(coop_world_path$, "")
			EndIf
	End Select
	coop_suppress = 0

	If ok = 0 Then
		m_section = Csection_menu
		coop_error$ = "Failed to load selected world/map!"
		coop_disconnect(0)
		Return 0
	EndIf

	; Configure host player unit
	If con_unit(1) Then
		TCunit\player_name$ = coop_name$
	EndIf
	g_player = 1
	m_section = Csection_game_sp
	If coop_seq_active = 0 Then m_menu = 0
	coop_status$ = "Hosting on port " + coop_port
	coop_last_pos_send = MilliSecs()
	coop_last_npc_send = MilliSecs()
	coop_last_time_send = MilliSecs()
	coop_last_ping_send = MilliSecs()
	Local hsx# = 0, hsy# = 0, hsz# = 0
	If Handle(g_cplayer) <> 0 Then
		hsx# = EntityX(g_cplayer\h)
		hsy# = EntityY(g_cplayer\h)
		hsz# = EntityZ(g_cplayer\h)
	EndIf
	coop_log("HOST started on port " + coop_port + " map=" + map_name$ + " ter_size=" + ter_size + " host_pos=(" + hsx# + "," + hsy# + "," + hsz# + ") obj_ser=" + object_serial + " unit_ser=" + unit_serial + " item_ser=" + item_serial)
	if_msg("Co-op Host started on port " + coop_port + " (Radmin VPN ready!)", Cbmpf_green)
	Return 1
End Function

Function coop_start_join(ip$, port)
	coop_disconnect(0)
	coop_net_init()
	coop_target_ip$ = Trim(ip$)
	coop_target_port = port
	If coop_target_port < 1024 Or coop_target_port > 65535 Then coop_target_port = Ccoop_default_port
	coop_name$ = coop_sanitize_name$(coop_name$)
	coop_error$ = ""
	coop_status$ = "Connecting to " + coop_target_ip$ + ":" + coop_target_port + "..."
	coop_connecting = 1
	coop_log("Joining " + coop_target_ip$ + ":" + coop_target_port + " as '" + coop_name$ + "'")

	Local stream = OpenTCPStream(coop_target_ip$, coop_target_port)
	If stream = 0 Then
		coop_error$ = "Could not connect to " + coop_target_ip$ + ":" + coop_target_port
		coop_status$ = ""
		coop_connecting = 0
		coop_log("ERROR: " + coop_error$)
		Return 0
	EndIf

	coop_mode = 2
	coop_suppress = 0
	coop_clear_sync_types()
	coop_server_peer = coop_peer_create(stream)
	coop_server_peer\state = 0
	coop_status$ = "Handshaking with host..."

	; Send HELLO
	coop_msg_begin(CMSG_HELLO)
	coop_w_short(Ccoop_proto_ver)
	coop_w_str(coop_name$)
	coop_msg_send(coop_server_peer)
	coop_log("Sent HELLO")
	Return 1
End Function

Function coop_disconnect(return_to_menu = 1)
	Local was_mode = coop_mode
	If was_mode <> 0 Then coop_log("Disconnecting (mode=" + was_mode + ")")

	If coop_map_rx_stream <> 0 Then
		CloseFile coop_map_rx_stream
		coop_map_rx_stream = 0
	EndIf

	Local p.Tcoop_peer
	For p = Each Tcoop_peer
		coop_peer_destroy(p)
	Next
	coop_server_peer = Null

	If coop_server <> 0 Then
		CloseTCPServer coop_server
		coop_server = 0
	EndIf

	coop_mode = 0
	coop_suppress = 0
	coop_connecting = 0
	coop_my_id = 1
	coop_map_rx_got = 0
	coop_map_rx_total = 0
	coop_clear_sync_types()

	If return_to_menu = 1 And was_mode <> 0 Then
		m_section = Csection_menu
		menu_set(Cmenu_coop)
	EndIf
End Function

Function coop_shutdown()
	coop_disconnect(0)
	If coop_tx_bank <> 0 Then FreeBank coop_tx_bank : coop_tx_bank = 0
	If coop_rx_bank <> 0 Then FreeBank coop_rx_bank : coop_rx_bank = 0
	If coop_map_tmp_bank <> 0 Then FreeBank coop_map_tmp_bank : coop_map_tmp_bank = 0
End Function

;############################################ Snapshot Transfer (Host -> Client)

Function coop_host_begin_map_send(p.Tcoop_peer)
	Local dir$ = coop_ensure_saves_dir$()
	Local path$ = dir$ + "\_coop_sync.s2"

	; Save live world silently (no loadscreen hijack)
	Local saved_mode = coop_suppress
	coop_suppress = 1
	; Save live world silently as "sav" so player unit #1 and exact unit/object/item state are preserved
	If save_map(path$, "sav", "", 1, 1, 1, 1, 1, 1, 1) = 0 Then
		coop_suppress = saved_mode
		coop_log("ERROR: Failed to save snapshot to " + path$)
		coop_msg_begin(CMSG_DENY)
		coop_w_str("Host failed to save world snapshot")
		coop_msg_send(p)
		Return 0
	EndIf
	coop_suppress = saved_mode

	Local sz = FileSize(path$)
	Local fs = ReadFile(path$)
	If fs = 0 Or sz <= 0 Then
		If fs <> 0 Then CloseFile fs
		coop_msg_begin(CMSG_DENY)
		coop_w_str("Host failed to read world snapshot")
		coop_msg_send(p)
		Return 0
	EndIf

	p\map_stream = fs
	p\map_total = sz
	p\map_sent = 0
	p\state = 1

	coop_msg_begin(CMSG_MAP_START)
	coop_w_int(sz)
	coop_msg_send(p)
	coop_log("Started map transfer to peer #" + p\player_id + " (" + sz + " bytes)")
	Return 1
End Function

Function coop_host_pump_map_send(p.Tcoop_peer)
	If p\state <> 1 Or p\map_stream = 0 Then Return
	If coop_map_tmp_bank = 0 Then coop_map_tmp_bank = CreateBank(Ccoop_map_chunk)

	; Send up to 4 chunks per frame (~32KB/frame = fast on LAN/Radmin without stalling render)
	Local iter
	For iter = 1 To 4
		If p\map_sent >= p\map_total Then
			CloseFile p\map_stream
			p\map_stream = 0
			p\state = 1

			; Choose spawn position near host so players start together (always above terrain!)
			Local sx# = 0, sy# = 20, sz# = 0, syaw# = 0
			If Handle(g_cplayer) <> 0 Then
				sx# = EntityX(g_cplayer\h) + Rnd(-22, 22)
				sz# = EntityZ(g_cplayer\h) + Rnd(-22, 22)
				Local ty# = e_tery(sx#, sz#)
				Local hcy# = EntityY(g_cplayer\h)
				sy# = ty# + Dunit_colyr#(1) + 4.0
				If hcy# > sy# Then sy# = hcy# + 2.0
				syaw# = EntityYaw(g_cplayer\h)
			EndIf

			; Spawn client unit on host immediately
			coop_suppress = 1
			set_unit(p\player_id, 1, sx#, sz#)
			If con_unit(p\player_id) Then
				pos_unit(TCunit, sx#, sy#, sz#)
				RotateEntity TCunit\h, 0, syaw#, 0
				TCunit\player_name$ = p\name$
			EndIf
			coop_suppress = 0

			coop_msg_begin(CMSG_MAP_END)
			coop_w_float(sx#)
			coop_w_float(sy#)
			coop_w_float(sz#)
			coop_w_float(syaw#)
			coop_w_int(object_serial)
			coop_w_int(unit_serial)
			coop_w_int(item_serial)
			coop_w_str(coop_name$)
			coop_msg_send(p)
			coop_log("Finished map transfer to peer #" + p\player_id + " spawn=(" + sx# + "," + sy# + "," + sz# + ")")
			Exit
		EndIf

		Local rem = p\map_total - p\map_sent
		If rem > Ccoop_map_chunk Then rem = Ccoop_map_chunk
		Local got = ReadBytes(coop_map_tmp_bank, p\map_stream, 0, rem)
		If got <= 0 Then Exit
		coop_msg_begin(CMSG_MAP_CHUNK)
		coop_w_short(got)
		coop_w_bytes(coop_map_tmp_bank, 0, got)
		coop_msg_send(p)
		p\map_sent = p\map_sent + got
	Next
End Function

;############################################ Per-frame Update

Function coop_update()
	If coop_mode = 0 Then Return
	Local now = MilliSecs()

	; ---------------- HOST ----------------
	If coop_mode = 1 Then
		; Accept new incoming connections
		If coop_server <> 0 Then
			Local new_s = AcceptTCPStream(coop_server)
			While new_s <> 0
				Local np.Tcoop_peer = coop_peer_create(new_s)
				coop_log("Incoming TCP connection from " + DottedIP(np\ip) + ":" + np\port)
				new_s = AcceptTCPStream(coop_server)
			Wend
		EndIf

		; Pump all peers & stream maps
		Local p.Tcoop_peer = First Tcoop_peer
		While p <> Null
			Local next_p.Tcoop_peer = After p
			Local alive = coop_peer_pump(p)
			If alive = 0 Then
				coop_host_drop_peer(p)
			Else
				If p\state = 1 Then
					coop_host_pump_map_send(p)
				EndIf
			EndIf
			p = next_p
		Wend

		; Only broadcast world state when actually in game
		If m_section = Csection_game_sp Then
			; Player pose ~20Hz
			If now - coop_last_pos_send >= 50 Then
				coop_last_pos_send = now
				coop_send_local_player_pos()
			EndIf
			; NPC positions ~10Hz
			If now - coop_last_npc_send >= 100 Then
				coop_last_npc_send = now
				coop_host_broadcast_npcs()
			EndIf
			; Clock & weather ~1Hz
			If now - coop_last_time_send >= 1000 Then
				coop_last_time_send = now
				coop_host_broadcast_time()
			EndIf
			; Ping ~2Hz
			If now - coop_last_ping_send >= 2000 Then
				coop_last_ping_send = now
				For p = Each Tcoop_peer
					If p\state = 2 Then
						p\ping_sent = now
						p\waiting_pong = 1
						coop_msg_begin(CMSG_PING)
						coop_w_int(now)
						coop_msg_send(p)
					EndIf
				Next
			EndIf
			; Smooth remote player avatars
			coop_update_remote_players()
			; Optional automated Adventure tour test (-coop_test_tour)
			coop_tour_update()
		EndIf

	; ---------------- CLIENT ----------------
	ElseIf coop_mode = 2 Then
		If coop_server_peer = Null Then
			coop_disconnect(1)
			Return
		EndIf
		If coop_peer_pump(coop_server_peer) = 0 Then
			coop_error$ = "Disconnected from host!"
			coop_log("Lost connection to host")
			coop_disconnect(1)
			Return
		EndIf
		If coop_mode = 2 And m_section = Csection_game_sp Then
			If now - coop_last_pos_send >= 50 Then
				coop_last_pos_send = now
				coop_send_local_player_pos()
			EndIf
			coop_update_remote_players()
			coop_update_remote_npcs()
		EndIf
	EndIf
End Function

Function coop_host_drop_peer(p.Tcoop_peer)
	If Handle(p) = 0 Then Return
	Local pid = p\player_id
	Local pname$ = p\name$
	coop_log("Peer disconnected: #" + pid + " (" + pname$ + ")")
	coop_peer_destroy(p)
	If pid > 0 Then
		coop_suppress = 1
		free_unit(pid, 1, 0)
		coop_suppress = 0
		coop_remove_rplayer(pid)
		coop_msg_begin(CMSG_PLAYER_LEAVE)
		coop_w_byte(pid)
		coop_w_str(pname$)
		coop_msg_broadcast(0, 1)
		if_msg(pname$ + " left the game.", Cbmpf_yellow)
	EndIf
End Function

;############################################ Outbound Periodic Sync

Function coop_send_local_player_pos()
	If Handle(g_cplayer) = 0 Then Return
	Local h = g_cplayer\h
	Local px# = EntityX(h)
	Local py# = EntityY(h)
	Local pz# = EntityZ(h)
	Local pp# = EntityPitch(cam)
	Local pyaw# = EntityYaw(cam)
	Local flags = 0
	Local move_d# = Sqr((px# - coop_last_move_x#)^2 + (pz# - coop_last_move_z#)^2)
	If move_d# > 0.3 Then flags = flags Or 1
	If py# < 0.0 Then flags = flags Or 2
	If g_cplayer\health# <= 0.0 Then flags = flags Or 4
	coop_last_move_x# = px#
	coop_last_move_z# = pz#

	coop_msg_begin(CMSG_PLAYER_POS)
	coop_w_byte(g_player)
	coop_w_float(px#)
	coop_w_float(py#)
	coop_w_float(pz#)
	coop_w_float(pp#)
	coop_w_float(pyaw#)
	coop_w_float(g_cplayer\health#)
	coop_w_float(g_cplayer\health_max#)
	coop_w_short(g_cplayer\player_weapon)
	coop_w_int(g_drive)
	coop_w_byte(flags)

	If coop_mode = 1 Then
		coop_msg_broadcast(0, 1)
	ElseIf coop_mode = 2 Then
		coop_msg_send(coop_server_peer)
	EndIf
End Function

Function coop_host_broadcast_time()
	coop_msg_begin(CMSG_TIME)
	coop_w_int(map_day)
	coop_w_byte(map_hour)
	coop_w_byte(map_minute)
	coop_w_byte(env_cweather)
	coop_w_byte(map_freezetime)
	coop_msg_broadcast(0, 1)
End Function

Function coop_host_broadcast_npcs()
	Local ready_clients = 0
	Local p.Tcoop_peer
	For p = Each Tcoop_peer
		If p\state = 2 Then ready_clients = ready_clients + 1
	Next
	If ready_clients = 0 Then Return

	Local now = MilliSecs()
	Local count = 0
	Local max_batch = 60

	; First pass: gather into temporary packet after writing count placeholder
	coop_msg_begin(CMSG_UNIT_POS)
	Local count_pos = coop_tx_pos
	coop_w_short(0)

	Local u.Tunit
	For u = Each Tunit
		If u\id >= 100 And u\h <> 0 Then
			If coop_near_any_player(u\h, 950.0) Then
				Local x# = EntityX(u\h)
				Local y# = EntityY(u\h)
				Local z# = EntityZ(u\h)
				Local yaw# = EntityYaw(u\h)
				Local ani = u\ani
				Local hp# = u\health#

				; Find/create sent tracker
				Local found = 0
				Local ns.Tcoop_npc_sent
				For ns = Each Tcoop_npc_sent
					If ns\id = u\id Then found = 1 : Exit
				Next
				If found = 0 Then
					ns = New Tcoop_npc_sent
					ns\id = u\id
					ns\lx# = -99999
				EndIf

				Local moved = (Abs(x# - ns\lx#) > 0.25 Or Abs(y# - ns\ly#) > 0.25 Or Abs(z# - ns\lz#) > 0.25)
				Local turned = (Abs(coop_angle_diff#(yaw#, ns\lyaw#)) > 2.0)
				Local changed = (ani <> ns\lani Or Abs(hp# - ns\lhp#) > 0.1)
				Local stale = (now - ns\last_sent > 1200)

				If moved Or turned Or changed Or stale Then
					coop_w_int(u\id)
					coop_w_float(x#)
					coop_w_float(y#)
					coop_w_float(z#)
					coop_w_float(yaw#)
					coop_w_short(ani)
					coop_w_float(hp#)
					ns\lx# = x# : ns\ly# = y# : ns\lz# = z# : ns\lyaw# = yaw#
					ns\lani = ani : ns\lhp# = hp# : ns\last_sent = now
					count = count + 1
					If count >= max_batch Then
						PokeShort coop_tx_bank, count_pos, count And $FFFF
						coop_msg_broadcast(0, 1)
						coop_msg_begin(CMSG_UNIT_POS)
						count_pos = coop_tx_pos
						coop_w_short(0)
						count = 0
					EndIf
				EndIf
			EndIf
		EndIf
	Next

	If count > 0 Then
		PokeShort coop_tx_bank, count_pos, count And $FFFF
		coop_msg_broadcast(0, 1)
		If coop_logged_first_npc = 0 Then
			coop_logged_first_npc = 1
			coop_log("Sent first NPC sync batch: " + count + " units")
		EndIf
	EndIf
End Function

;############################################ Smooth Remote Players & NPCs

Function coop_update_remote_players()
	Local alpha# = 0.28 * f#
	If alpha# > 0.75 Then alpha# = 0.75
	If alpha# < 0.12 Then alpha# = 0.12

	Local rp.Tcoop_rplayer
	For rp = Each Tcoop_rplayer
		If rp\id <> g_player Then
			If con_unit(rp\id) Then
				Local cx# = EntityX(TCunit\h)
				Local cy# = EntityY(TCunit\h)
				Local cz# = EntityZ(TCunit\h)
				Local d# = Sqr((rp\tx# - cx#)^2 + (rp\ty# - cy#)^2 + (rp\tz# - cz#)^2)
				If d# > 180.0 Then
					pos_unit(TCunit, rp\tx#, rp\ty#, rp\tz#)
				Else
					pos_unit(TCunit, cx# + (rp\tx# - cx#) * alpha#, cy# + (rp\ty# - cy#) * alpha#, cz# + (rp\tz# - cz#) * alpha#)
				EndIf
				Local nyaw# = EntityYaw(TCunit\h) + coop_angle_diff#(rp\tyaw#, EntityYaw(TCunit\h)) * alpha#
				RotateEntity TCunit\h, 0, nyaw#, 0
				TCunit\health# = rp\hp#
				TCunit\health_max# = rp\hp_max#
				TCunit\player_name$ = rp\name$
				TCunit\player_weapon = rp\weapon
				; Always keep remote player avatar visible!
				ShowEntity TCunit\h
				ShowEntity TCunit\mh
				EntityAlpha TCunit\mh, 1.0

				; Update simple animation state
				Local want_ani = 0
				If (rp\flags And 4) <> 0 Or rp\hp# <= 0.0 Then
					want_ani = 3
				ElseIf (rp\flags And 2) <> 0 Then
					want_ani = 2
				ElseIf (rp\flags And 1) <> 0 Or d# > 1.5 Then
					want_ani = 1
				EndIf
				If want_ani <> rp\anim_state Then
					rp\anim_state = want_ani
					Select want_ani
						Case 0
							If Dunit_ani_idle1(TCunit\typ, 1) > 0 Then Animate TCunit\mh, 1, Dunit_ani_idle1(TCunit\typ, 0), Dunit_ani_idle1(TCunit\typ, 1), 3
						Case 1
							If Dunit_ani_move(TCunit\typ, 1) > 0 Then Animate TCunit\mh, 1, Dunit_ani_move(TCunit\typ, 0), Dunit_ani_move(TCunit\typ, 1), 3
						Case 2
							If Dunit_ani_move(TCunit\typ, 1) > 0 Then Animate TCunit\mh, 1, Dunit_ani_move(TCunit\typ, 0) * 0.7, Dunit_ani_move(TCunit\typ, 1), 3
						Case 3
							If Dunit_ani_die(TCunit\typ, 1) > 0 Then Animate TCunit\mh, 3, Dunit_ani_die(TCunit\typ, 0), Dunit_ani_die(TCunit\typ, 1), 3
					End Select
				EndIf
			EndIf
		EndIf
	Next
End Function

Function coop_update_remote_npcs()
	Local alpha# = 0.25 * f#
	If alpha# > 0.7 Then alpha# = 0.7
	If alpha# < 0.1 Then alpha# = 0.1

	Local ru.Tcoop_runit
	For ru = Each Tcoop_runit
		If con_unit(ru\id) Then
			If TCunit\health_max# > 0.0 Then
				Local cx# = EntityX(TCunit\h)
				Local cy# = EntityY(TCunit\h)
				Local cz# = EntityZ(TCunit\h)
				Local d# = Sqr((ru\tx# - cx#)^2 + (ru\ty# - cy#)^2 + (ru\tz# - cz#)^2)
				If d# > 150.0 Then
					pos_unit(TCunit, ru\tx#, ru\ty#, ru\tz#)
				Else
					pos_unit(TCunit, cx# + (ru\tx# - cx#) * alpha#, cy# + (ru\ty# - cy#) * alpha#, cz# + (ru\tz# - cz#) * alpha#)
				EndIf
				Local nyaw# = EntityYaw(TCunit\h) + coop_angle_diff#(ru\tyaw#, EntityYaw(TCunit\h)) * alpha#
				RotateEntity TCunit\h, 0, nyaw#, 0
			EndIf
			If ru\ani <> TCunit\ani And ru\ani > 0 Then
				TCunit\ani = ru\ani
				If ru\ani = Dunit_ani_die(TCunit\typ, 1) Then
					Animate TCunit\mh, 3, Dunit_ani_die(TCunit\typ, 0), ru\ani, 2
				Else
					Animate TCunit\mh, 1, Dunit_ani_move(TCunit\typ, 0), ru\ani, 2
				EndIf
			EndIf
		Else
			Delete ru
		EndIf
	Next
End Function

;############################################ Outbound Action Helpers (Called from game hooks)

Function coop_send_chat(txt$)
	If coop_mode = 0 Then Return
	txt$ = Trim(txt$)
	If txt$ = "" Then Return
	coop_msg_begin(CMSG_CHAT)
	coop_w_byte(g_player)
	coop_w_str(txt$)
	If coop_mode = 1 Then
		coop_msg_broadcast(0, 1)
	Else
		coop_msg_send(coop_server_peer)
	EndIf
End Function

Function coop_send_attack(weapon_typ)
	If coop_mode = 0 Then Return
	coop_msg_begin(CMSG_PLAYER_ATTACK)
	coop_w_byte(g_player)
	coop_w_short(weapon_typ)
	If coop_mode = 1 Then
		coop_msg_broadcast(0, 1)
	Else
		coop_msg_send(coop_server_peer)
	EndIf
End Function

Function coop_send_projectile(ammo_typ, pitch#, yaw#, x#, y#, z#)
	If coop_mode = 0 Then Return
	coop_msg_begin(CMSG_PRO_ADD)
	coop_w_byte(g_player)
	coop_w_short(ammo_typ)
	coop_w_float(pitch#)
	coop_w_float(yaw#)
	coop_w_float(x#)
	coop_w_float(y#)
	coop_w_float(z#)
	If coop_mode = 1 Then
		coop_msg_broadcast(0, 1)
	Else
		coop_msg_send(coop_server_peer)
	EndIf
End Function

Function coop_req_pickup(item_id)
	If coop_mode <> 2 Then Return 0
	Local now = MilliSecs()
	If now - coop_last_pickup_req < 120 Then Return 1
	coop_last_pickup_req = now
	coop_msg_begin(CMSG_REQ_PICKUP)
	coop_w_int(item_id)
	coop_msg_send(coop_server_peer)
	Return 1
End Function

Function coop_req_drop(typ, count, x#, y#, z#)
	If coop_mode <> 2 Then Return
	coop_msg_begin(CMSG_REQ_DROP)
	coop_w_short(typ)
	coop_w_int(count)
	coop_w_float(x#)
	coop_w_float(y#)
	coop_w_float(z#)
	coop_msg_send(coop_server_peer)
End Function

Function coop_req_dmg_obj(obj_id, dmg#, kill, pick, px#, py#, pz#)
	If coop_mode <> 2 Then Return
	coop_msg_begin(CMSG_REQ_DMG_OBJ)
	coop_w_int(obj_id)
	coop_w_float(dmg#)
	coop_w_byte(kill)
	coop_w_byte(pick)
	coop_w_float(px#)
	coop_w_float(py#)
	coop_w_float(pz#)
	coop_msg_send(coop_server_peer)
End Function

Function coop_req_dmg_unit(unit_id, dmg#, kill, pick, px#, py#, pz#)
	If coop_mode <> 2 Then Return
	coop_msg_begin(CMSG_REQ_DMG_UNIT)
	coop_w_int(unit_id)
	coop_w_float(dmg#)
	coop_w_byte(kill)
	coop_w_byte(pick)
	coop_w_float(px#)
	coop_w_float(py#)
	coop_w_float(pz#)
	coop_msg_send(coop_server_peer)
End Function

Function coop_req_dmg_item(item_id, dmg#, kill)
	If coop_mode <> 2 Then Return
	coop_msg_begin(CMSG_REQ_DMG_ITEM)
	coop_w_int(item_id)
	coop_w_float(dmg#)
	coop_w_byte(kill)
	coop_msg_send(coop_server_peer)
End Function

Function coop_req_buildplace(x#, z#, yaw#, typ)
	If coop_mode <> 2 Then Return
	coop_msg_begin(CMSG_REQ_BUILDPLACE)
	coop_w_float(x#)
	coop_w_float(z#)
	coop_w_float(yaw#)
	coop_w_short(typ)
	coop_msg_send(coop_server_peer)
End Function

Function coop_req_build_add(obj_id, item_typ)
	If coop_mode <> 2 Then Return
	coop_msg_begin(CMSG_REQ_BUILD_ADD)
	coop_w_int(obj_id)
	coop_w_short(item_typ)
	coop_msg_send(coop_server_peer)
End Function

Function coop_req_store_obj(obj_id, item_typ, count)
	If coop_mode <> 2 Then Return
	coop_msg_begin(CMSG_REQ_STORE_OBJ)
	coop_w_int(obj_id)
	coop_w_short(item_typ)
	coop_w_int(count)
	coop_msg_send(coop_server_peer)
End Function

Function coop_req_take_obj(obj_id, item_id, count)
	If coop_mode <> 2 Then Return
	coop_msg_begin(CMSG_REQ_TAKE_OBJ)
	coop_w_int(obj_id)
	coop_w_int(item_id)
	coop_w_int(count)
	coop_msg_send(coop_server_peer)
End Function

Function coop_req_sleep()
	If coop_mode <> 2 Then Return
	coop_msg_begin(CMSG_REQ_SLEEP)
	coop_msg_send(coop_server_peer)
End Function

;############################################ Host Broadcast Helpers (Called from entity handlers)

Function coop_bcast_obj_add(o.Tobject)
	If coop_mode <> 1 Or coop_suppress <> 0 Or o = Null Then Return
	coop_msg_begin(CMSG_OBJ_ADD)
	coop_w_int(o\id)
	coop_w_short(o\typ)
	coop_w_float(EntityX(o\h))
	coop_w_float(EntityY(o\h))
	coop_w_float(EntityZ(o\h))
	coop_w_float(EntityYaw(o\h))
	coop_w_float(o\health#)
	coop_w_float(o\health_max#)
	coop_w_int(o\daytimer)
	coop_w_float(o\alpha#)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_obj_free(id)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_OBJ_FREE)
	coop_w_int(id)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_obj_hp(id, hp#)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_OBJ_HP)
	coop_w_int(id)
	coop_w_float(hp#)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_unit_add(u.Tunit)
	If coop_mode <> 1 Or coop_suppress <> 0 Or u = Null Then Return
	If u\id < 100 Then Return
	coop_msg_begin(CMSG_UNIT_ADD)
	coop_w_int(u\id)
	coop_w_short(u\typ)
	coop_w_float(EntityX(u\h))
	coop_w_float(EntityY(u\h))
	coop_w_float(EntityZ(u\h))
	coop_w_float(EntityYaw(u\h))
	coop_w_float(u\health#)
	coop_w_float(u\health_max#)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_unit_free(id)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	If id < 100 Then Return
	coop_msg_begin(CMSG_UNIT_FREE)
	coop_w_int(id)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_unit_hp(id, hp#, hp_max#)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	If id < 100 Then Return
	coop_msg_begin(CMSG_UNIT_HP)
	coop_w_int(id)
	coop_w_float(hp#)
	coop_w_float(hp_max#)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_unit_kill(id)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	If id < 100 Then Return
	coop_msg_begin(CMSG_UNIT_KILL)
	coop_w_int(id)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_item_add(it.Titem)
	If coop_mode <> 1 Or coop_suppress <> 0 Or it = Null Then Return
	; Only broadcast world items (not host's personal inventory)
	If it\parent_class = Cclass_unit And it\parent_id < 100 Then Return
	coop_msg_begin(CMSG_ITEM_ADD)
	coop_w_int(it\id)
	coop_w_short(it\typ)
	coop_w_float(EntityX(it\h))
	coop_w_float(EntityY(it\h))
	coop_w_float(EntityZ(it\h))
	coop_w_int(it\count)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_item_free(id, count)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_ITEM_FREE)
	coop_w_int(id)
	coop_w_int(count)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_item_count(id, count)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	coop_msg_begin(CMSG_ITEM_COUNT)
	coop_w_int(id)
	coop_w_int(count)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_item_store_obj(it.Titem, obj_id, parent_mode, x#, y#, z#)
	If coop_mode <> 1 Or coop_suppress <> 0 Or it = Null Then Return
	coop_msg_begin(CMSG_ITEM_STORE_OBJ)
	coop_w_int(it\id)
	coop_w_short(it\typ)
	coop_w_int(it\count)
	coop_w_int(obj_id)
	coop_w_byte(parent_mode)
	coop_w_float(x#)
	coop_w_float(y#)
	coop_w_float(z#)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_state_set(typ, pclass, pid, val, val_f#)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	If pclass = Cclass_unit And pid < 100 Then Return
	coop_msg_begin(CMSG_STATE_SET)
	coop_w_short(typ)
	coop_w_byte(pclass)
	coop_w_int(pid)
	coop_w_int(val)
	coop_w_float(val_f#)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_state_free(typ, pclass, pid)
	If coop_mode <> 1 Or coop_suppress <> 0 Then Return
	If pclass = Cclass_unit And pid < 100 Then Return
	coop_msg_begin(CMSG_STATE_FREE)
	coop_w_short(typ)
	coop_w_byte(pclass)
	coop_w_int(pid)
	coop_msg_broadcast(0, 1)
End Function

Function coop_bcast_sys_msg(txt$, col)
	If coop_mode <> 1 Then Return
	coop_msg_begin(CMSG_SYS_MSG)
	coop_w_str(txt$)
	coop_w_byte(col)
	coop_msg_broadcast(0, 1)
End Function

;############################################ Message Dispatcher

Function coop_handle_msg(peer.Tcoop_peer, msgid)
	Select msgid

		;---------------- Handshake (Host receives HELLO)
		Case CMSG_HELLO
			If coop_mode <> 1 Then Return
			Local ver = coop_r_short()
			Local cname$ = coop_sanitize_name$(coop_r_str$())
			If ver <> Ccoop_proto_ver Then
				coop_msg_begin(CMSG_DENY)
				coop_w_str("Protocol version mismatch (host v" + Ccoop_proto_ver + ")")
				coop_msg_send(peer)
				Return
			EndIf
			If coop_player_count() >= Ccoop_max_players Then
				coop_msg_begin(CMSG_DENY)
				coop_w_str("Server is full (" + Ccoop_max_players + " max)")
				coop_msg_send(peer)
				Return
			EndIf
			Local nid = coop_alloc_player_id()
			If nid = 0 Then
				coop_msg_begin(CMSG_DENY)
				coop_w_str("No free player IDs")
				coop_msg_send(peer)
				Return
			EndIf
			peer\player_id = nid
			peer\name$ = cname$
			coop_log("Accepted peer #" + nid + " name='" + cname$ + "'")

			coop_msg_begin(CMSG_WELCOME)
			coop_w_byte(nid)
			coop_w_str(coop_sv_name$)
			coop_w_str(map_name$)
			coop_w_int(map_day)
			coop_w_byte(map_hour)
			coop_w_byte(map_minute)
			coop_w_byte(env_cweather)
			coop_w_byte(map_freezetime)
			coop_msg_send(peer)

			coop_host_begin_map_send(peer)

		;---------------- Handshake (Client receives WELCOME)
		Case CMSG_WELCOME
			If coop_mode <> 2 Then Return
			coop_my_id = coop_r_byte()
			coop_sv_name$ = coop_r_str$()
			Local wmap$ = coop_r_str$()
			map_day = coop_r_int()
			map_hour = coop_r_byte()
			map_minute = coop_r_byte()
			env_cweather = coop_r_byte()
			map_freezetime = coop_r_byte()
			coop_local_item_serial = 1000000 + coop_my_id * 100000
			coop_status$ = "Joined as #" + coop_my_id + " - waiting for world..."
			coop_log("WELCOME: my_id=" + coop_my_id + " sv='" + coop_sv_name$ + "' map='" + wmap$ + "'")

		Case CMSG_DENY
			If coop_mode <> 2 Then Return
			Local reason$ = coop_r_str$()
			coop_error$ = "Denied: " + reason$
			coop_log("DENY: " + reason$)
			coop_disconnect(1)

		;---------------- Map Transfer (Client)
		Case CMSG_MAP_START
			If coop_mode <> 2 Then Return
			coop_map_rx_total = coop_r_int()
			coop_map_rx_got = 0
			Local sdir$ = coop_ensure_saves_dir$()
			coop_map_rx_path$ = sdir$ + "\_coop_client.s2"
			If coop_map_rx_stream <> 0 Then CloseFile coop_map_rx_stream
			coop_map_rx_stream = WriteFile(coop_map_rx_path$)
			If coop_map_rx_stream = 0 Then
				coop_error$ = "Cannot write temp world file!"
				coop_disconnect(1)
				Return
			EndIf
			If coop_map_tmp_bank = 0 Then coop_map_tmp_bank = CreateBank(Ccoop_map_chunk)
			coop_status$ = "Receiving world (0%)..."
			coop_log("MAP_START total=" + coop_map_rx_total)

		Case CMSG_MAP_CHUNK
			If coop_mode <> 2 Or coop_map_rx_stream = 0 Then Return
			Local clen = coop_r_short()
			If clen > 0 And clen <= Ccoop_map_chunk Then
				CopyBank coop_rx_bank, coop_rx_pos, coop_map_tmp_bank, 0, clen
				WriteBytes coop_map_tmp_bank, coop_map_rx_stream, 0, clen
				coop_map_rx_got = coop_map_rx_got + clen
				Local pct = 0
				If coop_map_rx_total > 0 Then pct = (coop_map_rx_got * 100) / coop_map_rx_total
				coop_status$ = "Receiving world (" + pct + "%)..."
			EndIf

		Case CMSG_MAP_END
			If coop_mode <> 2 Then Return
			If coop_map_rx_stream <> 0 Then
				CloseFile coop_map_rx_stream
				coop_map_rx_stream = 0
			EndIf
			coop_pending_spawn_x# = coop_r_float#()
			coop_pending_spawn_y# = coop_r_float#()
			coop_pending_spawn_z# = coop_r_float#()
			coop_pending_spawn_yaw# = coop_r_float#()
			Local h_obj_ser = coop_r_int()
			Local h_unit_ser = coop_r_int()
			Local h_item_ser = coop_r_int()
			coop_pending_host_name$ = coop_r_str$()
			coop_status$ = "Loading world..."
			coop_log("MAP_END got=" + coop_map_rx_got + "/" + coop_map_rx_total)

			; Load snapshot with suppression so no echoes fire (ensure game section for full init)
			coop_suppress = 1
			m_section = Csection_game_sp
			coop_log("Loading received snapshot: " + coop_map_rx_path$)
			Local lok = load_map(coop_map_rx_path$, "")
			coop_log("load_map returned: " + lok)
			If lok = 0 Then
				m_section = Csection_menu
				coop_suppress = 0
				coop_error$ = "Failed to load received world snapshot!"
				coop_disconnect(1)
				Return
			EndIf

			; Sync canonical serials
			If h_obj_ser > object_serial Then object_serial = h_obj_ser
			If h_unit_ser > unit_serial Then unit_serial = h_unit_ser
			If h_item_ser > item_serial Then item_serial = h_item_ser

			; Keep Host (id=1) visible & registered as remote player
			If con_unit(1) Then
				Local hrp.Tcoop_rplayer = coop_get_rplayer(1)
				hrp\name$ = coop_pending_host_name$
				hrp\tx# = EntityX(TCunit\h)
				hrp\ty# = EntityY(TCunit\h)
				hrp\tz# = EntityZ(TCunit\h)
				hrp\tyaw# = EntityYaw(TCunit\h)
				hrp\hp# = TCunit\health#
				hrp\hp_max# = TCunit\health_max#
				TCunit\player_name$ = coop_pending_host_name$
				ShowEntity TCunit\h
				ShowEntity TCunit\mh
			EndIf

			; Spawn our own player unit (remove any accidental duplicate)
			free_unit(coop_my_id, 1, 0)
			set_unit(coop_my_id, 1, coop_pending_spawn_x#, coop_pending_spawn_z#)
			If con_unit(coop_my_id) Then
				pos_unit(TCunit, coop_pending_spawn_x#, coop_pending_spawn_y#, coop_pending_spawn_z#)
				RotateEntity TCunit\h, 0, coop_pending_spawn_yaw#, 0
				RotateEntity cam, 0, coop_pending_spawn_yaw#, 0
				TCunit\player_name$ = coop_name$
			EndIf
			game_setplayer(coop_my_id)
			coop_suppress = 0

			; Enter game!
			m_section = Csection_game_sp
			m_menu = 0
			coop_connecting = 0
			coop_last_pos_send = MilliSecs()
			coop_msg_begin(CMSG_JOIN_DONE)
			coop_msg_send(coop_server_peer)
			coop_log("JOIN_DONE sent! In game as player #" + coop_my_id)
			if_msg("Connected to Co-op Host as " + coop_name$ + "!", Cbmpf_green)

		;---------------- Host receives JOIN_DONE
		Case CMSG_JOIN_DONE
			If coop_mode <> 1 Then Return
			peer\state = 2
			coop_log("Peer #" + peer\player_id + " (" + peer\name$ + ") is READY")

			; Register on host remote player list
			Local nrp.Tcoop_rplayer = coop_get_rplayer(peer\player_id)
			nrp\name$ = peer\name$
			If con_unit(peer\player_id) Then
				nrp\tx# = EntityX(TCunit\h)
				nrp\ty# = EntityY(TCunit\h)
				nrp\tz# = EntityZ(TCunit\h)
				nrp\tyaw# = EntityYaw(TCunit\h)
			EndIf

			; Notify everyone about the new player
			coop_msg_begin(CMSG_PLAYER_SPAWN)
			coop_w_byte(peer\player_id)
			coop_w_str(peer\name$)
			coop_w_float(nrp\tx#)
			coop_w_float(nrp\ty#)
			coop_w_float(nrp\tz#)
			coop_w_float(nrp\tyaw#)
			coop_w_float(100.0)
			coop_w_float(100.0)
			coop_msg_broadcast(peer\player_id, 1)

			; Tell the new player about ALL other already-connected players
			Local op.Tcoop_peer
			For op = Each Tcoop_peer
				If op\state = 2 And op\player_id <> peer\player_id Then
					If con_unit(op\player_id) Then
						coop_msg_begin(CMSG_PLAYER_SPAWN)
						coop_w_byte(op\player_id)
						coop_w_str(op\name$)
						coop_w_float(EntityX(TCunit\h))
						coop_w_float(EntityY(TCunit\h))
						coop_w_float(EntityZ(TCunit\h))
						coop_w_float(EntityYaw(TCunit\h))
						coop_w_float(TCunit\health#)
						coop_w_float(TCunit\health_max#)
						coop_msg_send(peer)
					EndIf
				EndIf
			Next

			if_msg(peer\name$ + " joined the game!", Cbmpf_green)
			coop_bcast_sys_msg(peer\name$ + " joined the game!", Cbmpf_green)
			coop_host_broadcast_time()
			coop_seq_send_active_to(peer)

		;---------------- Ping / Pong
		Case CMSG_PING
			Local pstamp = coop_r_int()
			coop_msg_begin(CMSG_PONG)
			coop_w_int(pstamp)
			coop_msg_send(peer)

		Case CMSG_PONG
			Local rstamp = coop_r_int()
			Local rtt = MilliSecs() - rstamp
			If rtt >= 0 And rtt < 10000 Then
				peer\ping = rtt
				peer\waiting_pong = 0
				If coop_mode = 2 Then coop_client_ping = rtt
				If coop_logged_first_pong = 0 Then
					coop_logged_first_pong = 1
					coop_log("First PONG RTT=" + rtt + "ms from peer #" + peer\player_id)
				EndIf
			EndIf

		;---------------- Player Spawn / Leave / Pose / Combat
		Case CMSG_PLAYER_SPAWN
			Local spid = coop_r_byte()
			Local spname$ = coop_r_str$()
			Local spx# = coop_r_float#()
			Local spy# = coop_r_float#()
			Local spz# = coop_r_float#()
			Local spyaw# = coop_r_float#()
			Local sphp# = coop_r_float#()
			Local sphpmax# = coop_r_float#()
			If spid <> g_player Then
				coop_suppress = 1
				If con_unit(spid) = 0 Then set_unit(spid, 1, spx#, spz#)
				If con_unit(spid) Then
					pos_unit(TCunit, spx#, spy#, spz#)
					RotateEntity TCunit\h, 0, spyaw#, 0
					TCunit\player_name$ = spname$
					TCunit\health# = sphp#
					TCunit\health_max# = sphpmax#
					ShowEntity TCunit\h
					ShowEntity TCunit\mh
				EndIf
				coop_suppress = 0
				Local srp.Tcoop_rplayer = coop_get_rplayer(spid)
				srp\name$ = spname$
				srp\tx# = spx# : srp\ty# = spy# : srp\tz# = spz# : srp\tyaw# = spyaw#
				srp\hp# = sphp# : srp\hp_max# = sphpmax#
			EndIf

		Case CMSG_PLAYER_LEAVE
			Local lpid = coop_r_byte()
			Local lpname$ = coop_r_str$()
			If lpid <> g_player Then
				coop_suppress = 1
				free_unit(lpid, 1, 0)
				coop_suppress = 0
				coop_remove_rplayer(lpid)
				if_msg(lpname$ + " left the game.", Cbmpf_yellow)
			EndIf

		Case CMSG_PLAYER_POS
			Local pid = coop_r_byte()
			Local px# = coop_r_float#()
			Local py# = coop_r_float#()
			Local pz# = coop_r_float#()
			Local pp# = coop_r_float#()
			Local pyaw# = coop_r_float#()
			Local php# = coop_r_float#()
			Local phpmax# = coop_r_float#()
			Local pwep = coop_r_short()
			Local pdrv = coop_r_int()
			Local pflg = coop_r_byte()
			If pid <> g_player Then
				If coop_mode = 1 And pid <> peer\player_id Then Return
				If con_unit(pid) = 0 Then
					coop_suppress = 1
					set_unit(pid, 1, px#, pz#)
					coop_suppress = 0
				EndIf
				Local rp2.Tcoop_rplayer = coop_get_rplayer(pid)
				If coop_mode = 1 Then rp2\name$ = peer\name$
				rp2\tx# = px# : rp2\ty# = py# : rp2\tz# = pz#
				rp2\tpitch# = pp# : rp2\tyaw# = pyaw#
				rp2\hp# = php# : rp2\hp_max# = phpmax#
				rp2\weapon = pwep : rp2\drive_id = pdrv : rp2\flags = pflg
				rp2\last_update = MilliSecs()
				If coop_logged_first_pos = 0 Then
					coop_logged_first_pos = 1
					coop_log("First PLAYER_POS from #" + pid + " pos=(" + px# + "," + py# + "," + pz# + ") hp=" + php#)
				EndIf
				; Host relays to all other clients
				If coop_mode = 1 Then
					coop_msg_begin(CMSG_PLAYER_POS)
					coop_w_byte(pid)
					coop_w_float(px#)
					coop_w_float(py#)
					coop_w_float(pz#)
					coop_w_float(pp#)
					coop_w_float(pyaw#)
					coop_w_float(php#)
					coop_w_float(phpmax#)
					coop_w_short(pwep)
					coop_w_int(pdrv)
					coop_w_byte(pflg)
					coop_msg_broadcast(pid, 1)
				EndIf
			EndIf

		Case CMSG_PLAYER_ATTACK
			Local apid = coop_r_byte()
			Local awep = coop_r_short()
			If apid <> g_player Then
				If con_unit(apid) Then
					If Dunit_ani_attack(TCunit\typ, 1) > 0 Then
						Animate TCunit\mh, 3, Dunit_ani_attack(TCunit\typ, 0), Dunit_ani_attack(TCunit\typ, 1), 1
					EndIf
				EndIf
				If coop_mode = 1 Then
					coop_msg_begin(CMSG_PLAYER_ATTACK)
					coop_w_byte(apid)
					coop_w_short(awep)
					coop_msg_broadcast(apid, 1)
				EndIf
			EndIf

		Case CMSG_PLAYER_DAMAGE
			If coop_mode <> 2 Then Return
			Local pdmg# = coop_r_float#()
			Local pkill = coop_r_byte()
			If Handle(g_cplayer) <> 0 Then
				TCunit.Tunit = g_cplayer
				coop_suppress = 1
				hurt_unit(pdmg#, pkill, 0)
				coop_suppress = 0
			EndIf

		Case CMSG_PRO_ADD
			Local psid = coop_r_byte()
			Local pammo = coop_r_short()
			Local prp# = coop_r_float#()
			Local pry# = coop_r_float#()
			Local prx# = coop_r_float#()
			Local pry2# = coop_r_float#()
			Local prz# = coop_r_float#()
			If psid <> g_player Then
				coop_suppress = 1
				If con_unit(psid) Then
					pro_add(psid, pammo, prp#, pry#)
					pro_ini()
				EndIf
				coop_suppress = 0
				If coop_mode = 1 Then
					coop_msg_begin(CMSG_PRO_ADD)
					coop_w_byte(psid)
					coop_w_short(pammo)
					coop_w_float(prp#)
					coop_w_float(pry#)
					coop_w_float(prx#)
					coop_w_float(pry2#)
					coop_w_float(prz#)
					coop_msg_broadcast(psid, 1)
				EndIf
			EndIf

		;---------------- Time & Weather (Client)
		Case CMSG_TIME
			If coop_mode <> 2 Then Return
			Local nday = coop_r_int()
			Local nhour = coop_r_byte()
			Local nmin = coop_r_byte()
			Local nweather = coop_r_byte()
			Local nfreeze = coop_r_byte()
			map_day = nday
			map_hour = nhour
			map_minute = nmin
			map_freezetime = nfreeze
			If env_cweather <> nweather Then
				e_environment_setweather(nweather)
			EndIf
			e_environment_update_light()
			If coop_logged_first_time = 0 Then
				coop_logged_first_time = 1
				coop_log("First TIME sync: Day " + nday + " " + nhour + ":" + nmin + " weather=" + nweather)
			EndIf

		Case CMSG_CHANGEDAY
			If coop_mode <> 2 Then Return
			map_day = coop_r_int()
			Local cdw = coop_r_byte()
			e_environment_setweather(cdw)

		;---------------- Objects (Client applies host authority)
		Case CMSG_OBJ_ADD
			If coop_mode <> 2 Then Return
			Local oid = coop_r_int()
			Local otyp = coop_r_short()
			Local ox# = coop_r_float#()
			Local oy# = coop_r_float#()
			Local oz# = coop_r_float#()
			Local oyaw# = coop_r_float#()
			Local ohp# = coop_r_float#()
			Local ohpmax# = coop_r_float#()
			Local oday = coop_r_int()
			Local oalp# = coop_r_float#()
			coop_suppress = 1
			free_object(oid, 0, 0, 1)
			set_object(oid, otyp, ox#, oz#, oyaw#)
			If TCobject <> Null Then
				PositionEntity TCobject\h, ox#, oy#, oz#
				If TCobject\ch <> 0 Then PositionEntity TCobject\ch, ox#, oy#, oz#
				TCobject\health# = ohp#
				TCobject\health_max# = ohpmax#
				TCobject\daytimer = oday
				TCobject\alpha# = oalp#
				EntityAlpha TCobject\h, oalp#
			EndIf
			If oid > object_serial Then object_serial = oid
			coop_suppress = 0

		Case CMSG_OBJ_FREE
			If coop_mode <> 2 Then Return
			Local foid = coop_r_int()
			coop_suppress = 1
			free_object(foid, 1, 1, 1)
			coop_suppress = 0

		Case CMSG_OBJ_HP
			If coop_mode <> 2 Then Return
			Local hoid = coop_r_int()
			Local hohp# = coop_r_float#()
			If con_object(hoid) Then
				TCobject\health# = hohp#
			EndIf

		;---------------- Units (Client applies host authority)
		Case CMSG_UNIT_ADD
			If coop_mode <> 2 Then Return
			Local uid = coop_r_int()
			Local utyp = coop_r_short()
			Local ux# = coop_r_float#()
			Local uy# = coop_r_float#()
			Local uz# = coop_r_float#()
			Local uyaw# = coop_r_float#()
			Local uhp# = coop_r_float#()
			Local uhpmax# = coop_r_float#()
			coop_suppress = 1
			free_unit(uid, 0, 0)
			set_unit(uid, utyp, ux#, uz#)
			If TCunit <> Null Then
				pos_unit(TCunit, ux#, uy#, uz#)
				RotateEntity TCunit\h, 0, uyaw#, 0
				TCunit\health# = uhp#
				TCunit\health_max# = uhpmax#
			EndIf
			If uid > unit_serial Then unit_serial = uid
			coop_suppress = 0

		Case CMSG_UNIT_FREE
			If coop_mode <> 2 Then Return
			Local fuid = coop_r_int()
			coop_suppress = 1
			free_unit(fuid, 1, 1)
			coop_suppress = 0

		Case CMSG_UNIT_HP
			If coop_mode <> 2 Then Return
			Local huid = coop_r_int()
			Local huhp# = coop_r_float#()
			Local huhpmax# = coop_r_float#()
			If con_unit(huid) Then
				TCunit\health# = huhp#
				TCunit\health_max# = huhpmax#
			EndIf

		Case CMSG_UNIT_KILL
			If coop_mode <> 2 Then Return
			Local kuid = coop_r_int()
			If con_unit(kuid) Then
				coop_suppress = 1
				TCunit\health# = 0
				TCunit\health_max# = 0
				If TCunit\ani <> Dunit_ani_die(TCunit\typ, 1) Then
					TCunit\ani = Dunit_ani_die(TCunit\typ, 1)
					Animate TCunit\mh, 3, Dunit_ani_die(TCunit\typ, 0), TCunit\ani
					play_soundset(Dunit_sfx(TCunit\typ), snd_die, TCunit\h)
				EndIf
				coop_suppress = 0
			EndIf

		Case CMSG_UNIT_POS
			If coop_mode <> 2 Then Return
			Local ncnt = coop_r_short()
			Local ni
			For ni = 1 To ncnt
				Local nid2 = coop_r_int()
				Local nx# = coop_r_float#()
				Local ny# = coop_r_float#()
				Local nz# = coop_r_float#()
				Local nyaw# = coop_r_float#()
				Local nani = coop_r_short()
				Local nhp# = coop_r_float#()
				If nid2 >= 100 Then
					Local ru.Tcoop_runit = coop_get_runit(nid2)
					ru\tx# = nx# : ru\ty# = ny# : ru\tz# = nz#
					ru\tyaw# = nyaw# : ru\ani = nani : ru\hp# = nhp#
					ru\last_update = MilliSecs()
					If con_unit(nid2) Then
						TCunit\health# = nhp#
					EndIf
				EndIf
			Next
			If coop_logged_first_npc = 0 And ncnt > 0 Then
				coop_logged_first_npc = 1
				coop_log("Received first NPC sync batch: " + ncnt + " units")
			EndIf

		;---------------- Items (Client applies host authority)
		Case CMSG_ITEM_ADD
			If coop_mode <> 2 Then Return
			Local iid = coop_r_int()
			Local ityp = coop_r_short()
			Local ix# = coop_r_float#()
			Local iy# = coop_r_float#()
			Local iz# = coop_r_float#()
			Local icnt = coop_r_int()
			coop_suppress = 1
			free_item(iid, -1)
			set_item(iid, ityp, ix#, iy#, iz#, icnt, 1)
			If iid > item_serial And iid < 1000000 Then item_serial = iid
			coop_suppress = 0

		Case CMSG_ITEM_FREE
			If coop_mode <> 2 Then Return
			Local fiid = coop_r_int()
			Local ficnt = coop_r_int()
			coop_suppress = 1
			free_item(fiid, ficnt)
			coop_suppress = 0

		Case CMSG_ITEM_COUNT
			If coop_mode <> 2 Then Return
			Local ciid = coop_r_int()
			Local cicnt = coop_r_int()
			If con_item(ciid) Then TCitem\count = cicnt

		Case CMSG_ITEM_POS
			If coop_mode <> 2 Then Return
			Local piid = coop_r_int()
			Local pix# = coop_r_float#()
			Local piy# = coop_r_float#()
			Local piz# = coop_r_float#()
			If con_item(piid) Then
				PositionEntity TCitem\h, pix#, piy#, piz#
			EndIf

		Case CMSG_ITEM_STORE_OBJ
			If coop_mode <> 2 Then Return
			Local siid = coop_r_int()
			Local sityp = coop_r_short()
			Local sicnt = coop_r_int()
			Local sobj = coop_r_int()
			Local spm = coop_r_byte()
			Local six# = coop_r_float#()
			Local siy# = coop_r_float#()
			Local siz# = coop_r_float#()
			coop_suppress = 1
			free_item(siid, -1)
			set_item(siid, sityp, six#, siy#, siz#, sicnt, 1)
			store_item(siid, Cclass_object, sobj, spm, six#, siy#, siz#)
			coop_suppress = 0

		Case CMSG_GIVE_ITEM
			If coop_mode <> 2 Then Return
			Local gtyp = coop_r_short()
			Local gcnt = coop_r_int()
			coop_suppress = 1
			Local lid = coop_alloc_local_item_id()
			set_item(lid, gtyp, 0, 0, 0, gcnt, 1)
			Local gst = store_item(lid, Cclass_unit, g_player, Cpm_in)
			If gst = 0 Then
				; Inventory became full between request and grant -> drop back via host
				free_item(lid, -1)
				coop_suppress = 0
				If Handle(g_cplayer) <> 0 Then
					coop_req_drop(gtyp, gcnt, EntityX(g_cplayer\h), EntityY(g_cplayer\h) + 5, EntityZ(g_cplayer\h))
				EndIf
				if_msg(sm$(181), Cbmpf_red)
			Else
				coop_suppress = 0
				p_add2d(set_scrx / 2, set_scry / 2, -2, gtyp)
				if_msg(ss$(sm$(180), Ditem_name$(gtyp), gcnt), Cbmpf_green)
				sfx sfx_collect
			EndIf

		;---------------- States
		Case CMSG_STATE_SET
			If coop_mode <> 2 Then Return
			Local sttyp = coop_r_short()
			Local stpc = coop_r_byte()
			Local stpid = coop_r_int()
			Local stval = coop_r_int()
			Local stvalf# = coop_r_float#()
			coop_suppress = 1
			set_state(sttyp, stpc, stpid)
			If TCstate <> Null Then
				TCstate\value = stval
				TCstate\value_f# = stvalf#
			EndIf
			coop_suppress = 0

		Case CMSG_STATE_FREE
			If coop_mode <> 2 Then Return
			Local fsttyp = coop_r_short()
			Local fstpc = coop_r_byte()
			Local fstpid = coop_r_int()
			coop_suppress = 1
			free_state(fsttyp, fstpc, fstpid)
			coop_suppress = 0

		;---------------- Client -> Host Requests
		Case CMSG_REQ_PICKUP
			If coop_mode <> 1 Then Return
			Local rpiid = coop_r_int()
			If con_item(rpiid) Then
				; Must be a world item (free or stored outside/in object)
				If TCitem\parent_class <> Cclass_unit Then
					Local rptyp = TCitem\typ
					Local rpcnt = TCitem\count
					free_item(rpiid, -1)
					coop_msg_begin(CMSG_GIVE_ITEM)
					coop_w_short(rptyp)
					coop_w_int(rpcnt)
					coop_msg_send(peer)
					coop_log("Pickup OK peer #" + peer\player_id + " item #" + rpiid + " typ=" + rptyp + " x" + rpcnt)
				EndIf
			EndIf

		Case CMSG_REQ_DROP
			If coop_mode <> 1 Then Return
			Local rdtyp = coop_r_short()
			Local rdcnt = coop_r_int()
			Local rdx# = coop_r_float#()
			Local rdy# = coop_r_float#()
			Local rdz# = coop_r_float#()
			If rdcnt > 0 And Len(Ditem_name$(rdtyp)) > 0 Then
				Local new_it = set_item(-1, rdtyp, rdx#, rdy#, rdz#, rdcnt, 0)
				If new_it > 0 Then
					merge_item(new_it)
				EndIf
			EndIf

		Case CMSG_REQ_DMG_OBJ
			If coop_mode <> 1 Then Return
			Local rdoid = coop_r_int()
			Local rdodmg# = coop_r_float#()
			Local rdokill = coop_r_byte()
			Local rdopick = coop_r_byte()
			Local rdopx# = coop_r_float#()
			Local rdopy# = coop_r_float#()
			Local rdopz# = coop_r_float#()
			If con_object(rdoid) Then
				Local spx2# = in_px# : Local spy2# = in_py# : Local spz2# = in_pz#
				If rdopick Then in_px# = rdopx# : in_py# = rdopy# : in_pz# = rdopz#
				damage_object(rdodmg#, rdokill, rdopick)
				If con_object(rdoid) Then coop_bcast_obj_hp(rdoid, TCobject\health#)
				in_px# = spx2# : in_py# = spy2# : in_pz# = spz2#
			EndIf

		Case CMSG_REQ_DMG_UNIT
			If coop_mode <> 1 Then Return
			Local rduid = coop_r_int()
			Local rdudmg# = coop_r_float#()
			Local rdukill = coop_r_byte()
			Local rdupick = coop_r_byte()
			Local rdupx# = coop_r_float#()
			Local rdupy# = coop_r_float#()
			Local rdupz# = coop_r_float#()
			If rduid = g_player Then
				; Damage host player!
				TCunit.Tunit = g_cplayer
				hurt_unit(rdudmg#, rdukill, 0)
			ElseIf rduid < 100 Then
				; Damage another remote player!
				Local tp.Tcoop_peer = coop_find_peer_by_id(rduid)
				If tp <> Null Then
					coop_msg_begin(CMSG_PLAYER_DAMAGE)
					coop_w_float(rdudmg#)
					coop_w_byte(rdukill)
					coop_msg_send(tp)
				EndIf
			ElseIf con_unit(rduid) Then
				Local spx3# = in_px# : Local spy3# = in_py# : Local spz3# = in_pz#
				If rdupick Then in_px# = rdupx# : in_py# = rdupy# : in_pz# = rdupz#
				hurt_unit(rdudmg#, rdukill, rdupick)
				If con_unit(rduid) Then
					coop_bcast_unit_hp(rduid, TCunit\health#, TCunit\health_max#)
				EndIf
				in_px# = spx3# : in_py# = spy3# : in_pz# = spz3#
			EndIf

		Case CMSG_REQ_DMG_ITEM
			If coop_mode <> 1 Then Return
			Local rdiid = coop_r_int()
			Local rdidmg# = coop_r_float#()
			Local rdikill = coop_r_byte()
			If con_item(rdiid) Then
				damage_item(rdidmg#, rdikill, 0)
			EndIf

		Case CMSG_REQ_BUILDPLACE
			If coop_mode <> 1 Then Return
			Local rbx# = coop_r_float#()
			Local rbz# = coop_r_float#()
			Local rbyaw# = coop_r_float#()
			Local rbtyp = coop_r_short()
			game_buildplace(rbx#, rbz#, rbyaw#, rbtyp)

		Case CMSG_REQ_BUILD_ADD
			If coop_mode <> 1 Then Return
			Local rbaoid = coop_r_int()
			Local rbaityp = coop_r_short()
			If con_object(rbaoid) Then
				If get_state(Cstate_buildplace, Cclass_object, rbaoid) Then
					Local bp_typ = TCstate\value
					Local bp_bid = 0
					Local tb.Tbui
					For tb = Each Tbui
						If tb\mode = 2 And tb\typ = bp_typ Then bp_bid = tb\id : Exit
					Next
					; Add the supplied item to the buildplace
					Local bit = set_item(-1, rbaityp, 0, 0, 0, 1, 1)
					If bit > 0 Then
						store_item(bit, Cclass_object, rbaoid, Cpm_in)
						coop_bcast_item_store_obj(TCitem, rbaoid, Cpm_in, 0, 0, 0)
					EndIf
					; Check if buildplace is now complete!
					If bp_bid <> 0 Then
						Local btotal = 0 : Local bcomp = 0
						For tb = Each Tbui
							If tb\id = bp_bid And tb\mode = 0 Then
								btotal = btotal + 1
								If get_stored_item(tb\typ, Cclass_object, rbaoid) Then
									If TCitem\count >= tb\count Then bcomp = bcomp + 1
								EndIf
							EndIf
						Next
						If btotal > 0 And bcomp >= btotal Then
							con_object(rbaoid)
							Local bx# = EntityX(TCobject\h)
							Local bz# = EntityZ(TCobject\h)
							Local byaw# = EntityYaw(TCobject\h)
							If bp_typ > 0 Then
								set_object(-1, bp_typ, bx#, bz#, byaw#)
							Else
								set_unit(-1, Abs(bp_typ), bx#, bz#)
								If TCunit <> Null Then RotateEntity TCunit\h, 0, byaw#, 0
							EndIf
							free_object(rbaoid)
							coop_bcast_sys_msg(peer\name$ + " finished building!", Cbmpf_green)
							if_msg(peer\name$ + " finished building!", Cbmpf_green)
						EndIf
					EndIf
				EndIf
			EndIf

		Case CMSG_REQ_STORE_OBJ
			If coop_mode <> 1 Then Return
			Local rsoid = coop_r_int()
			Local rsityp = coop_r_short()
			Local rsicnt = coop_r_int()
			If con_object(rsoid) And rsicnt > 0 Then
				Local sit = set_item(-1, rsityp, 0, 0, 0, rsicnt, 1)
				If sit > 0 Then
					If store_item(sit, Cclass_object, rsoid, Cpm_in) Then
						coop_bcast_item_store_obj(TCitem, rsoid, Cpm_in, 0, 0, 0)
					Else
						; Return to sender if full
						free_item(sit, -1)
						coop_msg_begin(CMSG_GIVE_ITEM)
						coop_w_short(rsityp)
						coop_w_int(rsicnt)
						coop_msg_send(peer)
					EndIf
				EndIf
			EndIf

		Case CMSG_REQ_TAKE_OBJ
			If coop_mode <> 1 Then Return
			Local rtoid = coop_r_int()
			Local rtiid = coop_r_int()
			Local rticnt = coop_r_int()
			If con_item(rtiid) Then
				If TCitem\parent_class = Cclass_object And TCitem\parent_id = rtoid Then
					Local ttyp = TCitem\typ
					Local ttake = rticnt
					If ttake > TCitem\count Then ttake = TCitem\count
					If ttake > 0 Then
						free_item(rtiid, ttake)
						coop_msg_begin(CMSG_GIVE_ITEM)
						coop_w_short(ttyp)
						coop_w_int(ttake)
						coop_msg_send(peer)
					EndIf
				EndIf
			EndIf

		Case CMSG_REQ_SLEEP
			If coop_mode <> 1 Then Return
			if_msg(peer\name$ + " rested - advancing day...", Cbmpf_yellow)
			coop_bcast_sys_msg(peer\name$ + " rested - advancing day...", Cbmpf_yellow)
			game_sleep()

		;---------------- Chat & System Messages
		Case CMSG_CHAT
			Local chid = coop_r_byte()
			Local chtxt$ = coop_r_str$()
			Local chname$ = "Player " + chid
			If chid = 1 Then
				chname$ = coop_name$
				If coop_mode = 2 Then chname$ = coop_pending_host_name$
			Else
				Local chrp.Tcoop_rplayer = coop_get_rplayer(chid)
				chname$ = chrp\name$
			EndIf
			if_msg(chname$ + ": " + chtxt$, 0, Cchatshow)
			If coop_mode = 1 Then
				coop_msg_begin(CMSG_CHAT)
				coop_w_byte(peer\player_id)
				coop_w_str(chtxt$)
				coop_msg_broadcast(peer\player_id, 1)
			EndIf

		Case CMSG_SYS_MSG
			Local smsg$ = coop_r_str$()
			Local scol = coop_r_byte()
			if_msg(smsg$, scol)

		Default
			coop_seq_handle_msg(peer, msgid)

	End Select
End Function
