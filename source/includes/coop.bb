;######################################################################################################
; Stranded II LAN Co-op - Entry Module
; Based on Stranded II source code by Unreal Software (www.unrealsoftware.de)
;######################################################################################################

Include "includes\coop_net.bb"
Include "includes\coop_sync.bb"
Include "includes\coop_seq.bb"
Include "includes\coop_ui.bb"

Function coop_init()
	coop_net_init()
	coop_parse_cmd()
	If coop_name$ = "" Then coop_name$ = set_name$
	If coop_name$ = "" Then coop_name$ = "Survivor"
	coop_log("coop_init done: cmd='" + set_cmd$ + "' auto_host=" + coop_auto_host + " auto_join='" + coop_auto_join$ + "' port=" + coop_port + " name='" + coop_name$ + "'")
End Function

; Parse co-op flags directly after all Global declarations are initialized
Function coop_parse_cmd()
	Local s$ = " " + Trim(set_cmd$) + " "
	Local sl = Len(s$)
	If sl <= 2 Then Return
	If Instr(Lower(s$), " -coop_log ") > 0 Then coop_log_enabled = 1
	If Instr(Lower(s$), " -coop_host ") > 0 Then coop_auto_host = 1
	If Instr(Lower(s$), " -coop_test_tour ") > 0 Then coop_test_tour = 1
	Local p
	p = Instr(Lower(s$), " -coop_join ")
	If p > 0 Then
		Local jv$ = coop_cmd_val$(s$, p + 12)
		If jv$ <> "" Then
			coop_auto_join$ = jv$
			coop_target_ip$ = jv$
		EndIf
	EndIf
	p = Instr(Lower(s$), " -coop_port ")
	If p > 0 Then
		Local pv = Int(coop_cmd_val$(s$, p + 12))
		If pv >= 1024 And pv <= 65535 Then
			coop_port = pv
			coop_target_port = pv
		EndIf
	EndIf
	p = Instr(Lower(s$), " -coop_name ")
	If p > 0 Then
		Local nv$ = coop_cmd_val$(s$, p + 12)
		If nv$ <> "" Then coop_name$ = nv$
	EndIf
	p = Instr(Lower(s$), " -coop_map ")
	If p > 0 Then
		Local mv$ = coop_cmd_val$(s$, p + 11)
		If mv$ <> "" Then
			coop_world_type = 1
			coop_world_path$ = mv$
		EndIf
	EndIf
End Function

Function coop_cmd_val$(s$, startpos)
	Local l = Len(s$)
	While startpos <= l And Mid(s$, startpos, 1) = " "
		startpos = startpos + 1
	Wend
	If startpos > l Then Return ""
	If Mid(s$, startpos, 1) = Chr(34) Then
		startpos = startpos + 1
		Local qe = Instr(s$, Chr(34), startpos)
		If qe = 0 Then qe = l + 1
		Return Mid(s$, startpos, qe - startpos)
	EndIf
	Local sp = Instr(s$, " ", startpos)
	If sp = 0 Then sp = l + 1
	Return Mid(s$, startpos, sp - startpos)
End Function

; Auto-launch helper for CLI flags (-coop_host / -coop_join)
Function coop_auto_start()
	If coop_auto_host = 1 Then
		coop_auto_host = 0
		coop_start_host(coop_port)
	ElseIf coop_auto_join$ <> "" Then
		Local ip$ = coop_auto_join$
		coop_auto_join$ = ""
		coop_start_join(ip$, coop_target_port)
	EndIf
End Function
