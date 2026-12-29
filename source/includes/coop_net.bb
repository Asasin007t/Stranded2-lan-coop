;######################################################################################################
; Stranded II LAN Co-op - Transport Layer (Framed Binary TCP)
; Designed for LAN and Radmin VPN (default port 36963)
;######################################################################################################

Const Ccoop_proto_ver = 1
Const Ccoop_default_port = 36963
Const Ccoop_max_packet = 65500
Const Ccoop_map_chunk = 8192
Const Ccoop_max_players = 8

; Network peer state (one per connected client on host; one for server on client)
Type Tcoop_peer
	Field stream					; TCP stream handle
	Field ip						; Peer IP (int)
	Field port						; Peer port
	Field player_id					; Assigned player unit ID (1..99), 0 if handshaking
	Field name$						; Player display name
	Field state						; 0=handshake, 1=transferring_map, 2=ready
	Field in_bank					; Accumulation receive buffer
	Field in_len					; Current valid bytes in in_bank
	Field map_stream				; Open ReadFile handle while streaming map (host only)
	Field map_total					; Total map bytes
	Field map_sent					; Bytes sent so far
	Field last_seen					; MilliSecs() of last received packet
	Field ping						; Last measured RTT (ms)
	Field ping_sent					; MilliSecs() of last ping sent
	Field waiting_pong				; 1 if awaiting pong
End Type

; Outgoing packet builder globals (reusable bank)
Global coop_tx_bank = 0
Global coop_tx_pos = 0

; Incoming packet reader globals
Global coop_rx_bank = 0
Global coop_rx_pos = 0
Global coop_rx_len = 0

; Logging
Global coop_log_enabled = 0
Global coop_log_file$ = "coop_debug.log"

Function coop_log(msg$)
	If coop_log_enabled = 0 Then Return
	Local fname$ = coop_log_file$
	If coop_mode = 1 Then fname$ = "coop_host.log"
	If coop_mode = 2 Then fname$ = "coop_client.log"
	Local lp$ = fname$
	If set_rootdir$ <> "" Then lp$ = set_rootdir$ + fname$
	Local f = OpenFile(lp$)
	If f = 0 Then
		f = WriteFile(lp$)
	Else
		SeekFile f, FileSize(lp$)
	EndIf
	If f <> 0 Then
		Local tag$ = "SP"
		If coop_mode = 1 Then tag$ = "HOST"
		If coop_mode = 2 Then tag$ = "CLI#" + g_player
		WriteLine f, "[" + CurrentTime() + "][" + MilliSecs() + "][" + tag$ + "] " + msg$
		CloseFile f
	EndIf
End Function

Function coop_net_init()
	If coop_tx_bank = 0 Then coop_tx_bank = CreateBank(65536)
	If coop_rx_bank = 0 Then coop_rx_bank = CreateBank(65536)
End Function

;############################################ Packet Writer (Single-bank atomic send)

Function coop_msg_begin(msgid)
	If coop_tx_bank = 0 Then coop_tx_bank = CreateBank(65536)
	PokeShort coop_tx_bank, 0, 0
	PokeByte coop_tx_bank, 2, msgid And $FF
	coop_tx_pos = 3
End Function

Function coop_w_byte(v)
	If coop_tx_pos + 1 > 65530 Then Return
	PokeByte coop_tx_bank, coop_tx_pos, v And $FF
	coop_tx_pos = coop_tx_pos + 1
End Function

Function coop_w_short(v)
	If coop_tx_pos + 2 > 65530 Then Return
	PokeShort coop_tx_bank, coop_tx_pos, v And $FFFF
	coop_tx_pos = coop_tx_pos + 2
End Function

Function coop_w_int(v)
	If coop_tx_pos + 4 > 65530 Then Return
	PokeInt coop_tx_bank, coop_tx_pos, v
	coop_tx_pos = coop_tx_pos + 4
End Function

Function coop_w_float(v#)
	If coop_tx_pos + 4 > 65530 Then Return
	PokeFloat coop_tx_bank, coop_tx_pos, v#
	coop_tx_pos = coop_tx_pos + 4
End Function

Function coop_w_str(s$)
	Local l = Len(s$)
	If l > 255 Then l = 255
	If coop_tx_pos + 1 + l > 65530 Then l = 65530 - coop_tx_pos - 1
	If l < 0 Then l = 0
	PokeByte coop_tx_bank, coop_tx_pos, l
	coop_tx_pos = coop_tx_pos + 1
	Local i
	For i = 1 To l
		PokeByte coop_tx_bank, coop_tx_pos, Asc(Mid(s$, i, 1)) And $FF
		coop_tx_pos = coop_tx_pos + 1
	Next
End Function

Function coop_w_bytes(src_bank, offset, count)
	If count <= 0 Then Return
	If coop_tx_pos + count > 65530 Then Return
	CopyBank src_bank, offset, coop_tx_bank, coop_tx_pos, count
	coop_tx_pos = coop_tx_pos + count
End Function

Function coop_msg_send(peer.Tcoop_peer)
	If peer = Null Then Return 0
	If peer\stream = 0 Then Return 0
	Local payload_len = coop_tx_pos - 2
	If payload_len <= 0 Or payload_len > Ccoop_max_packet Then Return 0
	PokeShort coop_tx_bank, 0, payload_len And $FFFF
	Local sent = WriteBytes(coop_tx_bank, peer\stream, 0, coop_tx_pos)
	If sent <> coop_tx_pos Then
		coop_log("WARN: partial write " + sent + "/" + coop_tx_pos + " to peer #" + peer\player_id)
		Return 0
	EndIf
	Return 1
End Function

; Broadcast current outgoing buffer to all ready clients (host)
Function coop_msg_broadcast(exclude_player_id = 0, ready_only = 1)
	If coop_mode <> 1 Then Return
	Local payload_len = coop_tx_pos - 2
	If payload_len <= 0 Or payload_len > Ccoop_max_packet Then Return
	PokeShort coop_tx_bank, 0, payload_len And $FFFF
	Local p.Tcoop_peer
	For p = Each Tcoop_peer
		If p\stream <> 0 Then
			If exclude_player_id = 0 Or p\player_id <> exclude_player_id Then
				If ready_only = 0 Or p\state = 2 Then
					WriteBytes(coop_tx_bank, p\stream, 0, coop_tx_pos)
				EndIf
			EndIf
		EndIf
	Next
End Function

;############################################ Packet Reader

Function coop_r_byte()
	If coop_rx_pos + 1 > coop_rx_len Then Return 0
	Local v = PeekByte(coop_rx_bank, coop_rx_pos)
	coop_rx_pos = coop_rx_pos + 1
	Return v
End Function

Function coop_r_short()
	If coop_rx_pos + 2 > coop_rx_len Then Return 0
	Local v = PeekShort(coop_rx_bank, coop_rx_pos) And $FFFF
	coop_rx_pos = coop_rx_pos + 2
	Return v
End Function

Function coop_r_int()
	If coop_rx_pos + 4 > coop_rx_len Then Return 0
	Local v = PeekInt(coop_rx_bank, coop_rx_pos)
	coop_rx_pos = coop_rx_pos + 4
	Return v
End Function

Function coop_r_float#()
	If coop_rx_pos + 4 > coop_rx_len Then Return 0.0
	Local v# = PeekFloat(coop_rx_bank, coop_rx_pos)
	coop_rx_pos = coop_rx_pos + 4
	Return v#
End Function

Function coop_r_str$()
	If coop_rx_pos + 1 > coop_rx_len Then Return ""
	Local l = PeekByte(coop_rx_bank, coop_rx_pos)
	coop_rx_pos = coop_rx_pos + 1
	If l <= 0 Then Return ""
	If coop_rx_pos + l > coop_rx_len Then l = coop_rx_len - coop_rx_pos
	Local s$ = ""
	Local i
	For i = 1 To l
		s$ = s$ + Chr(PeekByte(coop_rx_bank, coop_rx_pos))
		coop_rx_pos = coop_rx_pos + 1
	Next
	Return s$
End Function

;############################################ Peer helpers

Function coop_peer_create.Tcoop_peer(stream)
	Local p.Tcoop_peer = New Tcoop_peer
	p\stream = stream
	p\ip = TCPStreamIP(stream)
	p\port = TCPStreamPort(stream)
	p\player_id = 0
	p\name$ = ""
	p\state = 0
	p\in_bank = CreateBank(131072)
	p\in_len = 0
	p\map_stream = 0
	p\map_total = 0
	p\map_sent = 0
	p\last_seen = MilliSecs()
	p\ping = 0
	p\ping_sent = MilliSecs()
	p\waiting_pong = 0
	Return p
End Function

Function coop_peer_destroy(p.Tcoop_peer)
	If p = Null Then Return
	If p\map_stream <> 0 Then
		CloseFile p\map_stream
		p\map_stream = 0
	EndIf
	If p\stream <> 0 Then
		CloseTCPStream p\stream
		p\stream = 0
	EndIf
	If p\in_bank <> 0 Then
		FreeBank p\in_bank
		p\in_bank = 0
	EndIf
	Delete p
End Function

Function coop_find_peer_by_id.Tcoop_peer(player_id)
	Local p.Tcoop_peer
	For p = Each Tcoop_peer
		If p\player_id = player_id Then Return p
	Next
	Return Null
End Function

; Read available bytes from peer into its accumulation buffer and dispatch complete frames
; Returns 0 if peer disconnected
Function coop_peer_pump(p.Tcoop_peer)
	If p = Null Then Return 0
	If p\stream = 0 Then Return 0

	; Read any available data into accumulation buffer
	Local avail = ReadAvail(p\stream)
	If avail > 0 Then
		Local space = BankSize(p\in_bank) - p\in_len
		If avail > space Then avail = space
		If avail > 0 Then
			Local got = ReadBytes(p\in_bank, p\stream, p\in_len, avail)
			If got > 0 Then
				p\in_len = p\in_len + got
				p\last_seen = MilliSecs()
			EndIf
		EndIf
	EndIf

	; Dispatch complete packets (capped per frame for smoothness)
	Local processed = 0
	While p\in_len >= 2 And processed < 64
		Local pkt_len = PeekShort(p\in_bank, 0) And $FFFF
		If pkt_len <= 0 Or pkt_len > Ccoop_max_packet Then
			coop_log("ERROR: invalid packet length " + pkt_len + " from peer #" + p\player_id)
			Return 0
		EndIf
		Local total_len = 2 + pkt_len
		If p\in_len < total_len Then Exit

		; Copy payload to rx_bank (skip 2-byte length header)
		CopyBank p\in_bank, 2, coop_rx_bank, 0, pkt_len
		coop_rx_pos = 0
		coop_rx_len = pkt_len

		; Shift remaining buffer bytes down
		Local rem = p\in_len - total_len
		If rem > 0 Then
			CopyBank p\in_bank, total_len, p\in_bank, 0, rem
		EndIf
		p\in_len = rem

		; Dispatch message (note: handler may trigger disconnect/delete)
		Local msgid = coop_r_byte()
		coop_handle_msg(p, msgid)
		processed = processed + 1

		; Re-check handle validity in case handler disconnected/deleted this peer
		If Handle(p) = 0 Then Return 0
		If p\stream = 0 Then Return 0
	Wend

	; Check EOF only after draining available packets
	If Handle(p) = 0 Then Return 0
	If ReadAvail(p\stream) = 0 Then
		If Eof(p\stream) Then
			coop_log("EOF detected on peer #" + p\player_id)
			Return 0
		EndIf
	EndIf

	Return 1
End Function

; Convert dotted IPv4 string to int for validation (optional helper)
Function coop_valid_ip(ip$)
	ip$ = Trim(ip$)
	If Len(ip$) < 7 Then Return 0
	Return 1
End Function
