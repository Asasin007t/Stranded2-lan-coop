$ErrorActionPreference = "Stop"
$ROOT = "D:\work\Stranded2-Coop\source"
$enc = [System.Text.Encoding]::GetEncoding(1252)

function Read-BB([string]$rel) { return [System.IO.File]::ReadAllText((Join-Path $ROOT $rel), $enc) }
function Write-BB([string]$rel, [string]$text) { [System.IO.File]::WriteAllText((Join-Path $ROOT $rel), $text, $enc) }

function Replace-Once([string]$rel, [string]$old, [string]$new, [string]$label) {
    $src = Read-BB $rel
    $oldC = $old.Replace("`r`n", "`n").Replace("`n", "`r`n")
    $newC = $new.Replace("`r`n", "`n").Replace("`n", "`r`n")
    if ($src.Contains($newC)) {
        Write-Host "SKIP (already patched): $rel [$label]"
        return
    }
    $idx = $src.IndexOf($oldC, [System.StringComparison]::Ordinal)
    if ($idx -lt 0) {
        $oldL = $old.Replace("`r`n", "`n")
        $newL = $new.Replace("`r`n", "`n")
        $idx = $src.IndexOf($oldL, [System.StringComparison]::Ordinal)
        if ($idx -lt 0) { throw "FAILED match in $rel [$label]:`n$($old.Substring(0, [Math]::Min(180, $old.Length)))" }
        $idx2 = $src.IndexOf($oldL, $idx + 1, [System.StringComparison]::Ordinal)
        if ($idx2 -ge 0) { throw "AMBIGUOUS LF match in $rel [$label]" }
        $src = $src.Substring(0, $idx) + $newL + $src.Substring($idx + $oldL.Length)
    } else {
        $idx2 = $src.IndexOf($oldC, $idx + 1, [System.StringComparison]::Ordinal)
        if ($idx2 -ge 0) { throw "AMBIGUOUS CRLF match in $rel [$label]" }
        $src = $src.Substring(0, $idx) + $newC + $src.Substring($idx + $oldC.Length)
    }
    Write-BB $rel $src
    Write-Host "PATCHED: $rel [$label]"
}

# 1. game_sequences.bb
Replace-Once "includes\game_sequences.bb" @'
	;Activate Sequence Debug?
	If set_debug=1 Then
		set_debug_seq=1
	EndIf
End Function
'@ @'
	;Activate Sequence Debug?
	If set_debug=1 Then
		set_debug_seq=1
	EndIf
	;Co-op broadcast/record
	coop_seq_on_start()
End Function
'@ "seq_start hook"

Replace-Once "includes\game_sequences.bb" @'
	;CLS off
	seq_cls=0
End Function
'@ @'
	;CLS off
	seq_cls=0
	;Co-op broadcast
	coop_seq_on_end()
End Function
'@ "seq_end hook"

Replace-Once "includes\game_sequences.bb" @'
				;Event
				Case "event"
					If Tseq\in[0]=0 Then
						parse_globalevent(Tseq\txt$[0],"performed by seqevent")
					Else
						parse_emuevent(Tseq\in[0],Tseq\in[1],Tseq\txt$[0])
					EndIf	
				;Script
				Case "script"
					parse_task(0,0,"sequence","triggered by seqscript command",Tseq\txt$[0])
'@ @'
				;Event
				Case "event"
					If coop_mode<>2 Then
						If Tseq\in[0]=0 Then
							parse_globalevent(Tseq\txt$[0],"performed by seqevent")
						Else
							parse_emuevent(Tseq\in[0],Tseq\in[1],Tseq\txt$[0])
						EndIf
					EndIf
				;Script
				Case "script"
					If coop_mode<>2 Then
						parse_task(0,0,"sequence","triggered by seqscript command",Tseq\txt$[0])
					EndIf
'@ "seq_update skip scripts on client"

Replace-Once "includes\game_sequences.bb" @'
Function seq_addevent(event$)
	;New Tseq
	Tseq.Tseq=New Tseq
'@ @'
Function seq_addevent(event$)
	Local coop_prev_seq.Tseq=Last Tseq
	;New Tseq
	Tseq.Tseq=New Tseq
'@ "seq_addevent mark prev"

Replace-Once "includes\game_sequences.bb" @'
		;Default
		Default con_add("INTERNAL ERROR: invalid event '"+event$+"' for seq_addevent",Cbmpf_red)
			
	End Select
End Function
'@ @'
		;Default
		Default con_add("INTERNAL ERROR: invalid event '"+event$+"' for seq_addevent",Cbmpf_red)
			
	End Select
	;Co-op record/broadcast every Tseq added in this call (supports campath/timedcampath)
	If coop_mode=1 Then
		Local coop_it_seq.Tseq
		If coop_prev_seq=Null Then
			coop_it_seq=First Tseq
		Else
			coop_it_seq=After coop_prev_seq
		EndIf
		While coop_it_seq<>Null
			coop_seq_on_event(coop_it_seq)
			coop_it_seq=After coop_it_seq
		Wend
	EndIf
End Function
'@ "seq_addevent broadcast"

# 2. game_input.bb (cutscene skip request for clients)
Replace-Once "includes\game_input.bb" @'
		ElseIf m_menu=Cmenu_if_movie
			If in_escape Then
				If seq_skipable=1 Then
					Local time=(MilliSecs()-seq_start)+1
					ht=0
					For Tseq.Tseq=Each Tseq
						Delete Tseq
					Next
					seq_end()
					parse_globalevent("skipsequence","sequence skipped by user")
				EndIf
			EndIf
		EndIf
'@ @'
		ElseIf m_menu=Cmenu_if_movie
			If in_escape Then
				If seq_skipable=1 Then
					If coop_mode=2 Then
						coop_req_seq_skip()
					Else
						Local time=(MilliSecs()-seq_start)+1
						ht=0
						For Tseq.Tseq=Each Tseq
							Delete Tseq
						Next
						seq_end()
						parse_globalevent("skipsequence","sequence skipped by user")
					EndIf
				EndIf
			EndIf
		EndIf
'@ "skipsequence coop hook"

# 3. cull.bb (host-authoritative Adventure map transitions!)
Replace-Once "includes\cull.bb" @'
				;Loadmap
				Case 5
					Delete Tin_quicksave
					load_map(tmp_loadmapcmdmap$,"")
'@ @'
				;Loadmap
				Case 5
					Delete Tin_quicksave
					If coop_mode=2 Then
						;Client waits for host to push new map snapshot
					ElseIf coop_mode=1 Then
						coop_seq_clear()
						coop_last_music$=""
						coop_last_blur#=0.0
						coop_suppress=1
						Local coop_lm_ok=load_map(tmp_loadmapcmdmap$,"")
						coop_suppress=0
						If coop_lm_ok Then coop_host_after_loadmap(tmp_loadmapcmdmap$)
					Else
						load_map(tmp_loadmapcmdmap$,"")
					EndIf
'@ "cull loadmap coop transition"

# 4. game_functions.bb (explosion FX sync)
Replace-Once "includes\game_functions.bb" @'
Function game_explosion(x#,y#,z#,range#=50.,damage#=50.,style=1)
	Local p=CreatePivot()
'@ @'
Function game_explosion(x#,y#,z#,range#=50.,damage#=50.,style=1)
	If coop_mode=1 And coop_suppress=0 Then coop_bcast_fx_explosion(x#,y#,z#,range#,damage#,style)
	Local p=CreatePivot()
'@ "explosion sync"

# 5. sfx.bb (music sync)
Replace-Once "includes\sfx.bb" @'
Function sfx_music(file$,vol#=1.)
	If mfx_file<>0 Then FreeSound(mfx_file)
'@ @'
Function sfx_music(file$,vol#=1.)
	If coop_mode=1 Then coop_bcast_fx_music(file$,vol#)
	If mfx_file<>0 Then FreeSound(mfx_file)
'@ "music sync"

# 6. unitpath.bb (yacht & NPC cutscene paths!)
Replace-Once "includes\unitpath.bb" @'
	If c>255 Then
		If set_debug Then
			con_add("ERROR: Unitpath nodes are limited to 256 per unit!",Cbmpf_red)
		EndIf
		Delete Tup
	EndIf
	;con_add("unitpath add "+unit+" -> "+info)
End Function
'@ @'
	If c>255 Then
		If set_debug Then
			con_add("ERROR: Unitpath nodes are limited to 256 per unit!",Cbmpf_red)
		EndIf
		Delete Tup
	Else
		If coop_mode=1 And coop_suppress=0 Then coop_bcast_unit_path(unit,info)
	EndIf
	;con_add("unitpath add "+unit+" -> "+info)
End Function
'@ "up_addnode sync"

Replace-Once "includes\unitpath.bb" @'
Function up_free(unit)
'@ @'
Function up_free(unit)
	If coop_mode=1 And coop_suppress=0 Then coop_bcast_unit_freepath(unit)
'@ "up_free sync"

# 7. parser_commands.bb (thunder, flash, blur, credits)
Replace-Once "includes\parser_commands.bb" @'
		Case "credits"
			menu_start()
			menu_set(Cmenu_credits,0)
			jumptosemi=0
'@ @'
		Case "credits"
			If coop_mode=1 Then coop_bcast_credits()
			menu_start()
			menu_set(Cmenu_credits,0)
			jumptosemi=0
'@ "credits sync"

Replace-Once "includes\parser_commands.bb" @'
		Case "thunder"
			sfx sfx_thunder(Rand(0,2))
			p_add(0,0,0,Cp_flash,Rnd(0.1,0.3),Rnd(1))
			EntityColor TCp\h,255,255,255
			EntityBlend TCp\h,3
'@ @'
		Case "thunder"
			sfx sfx_thunder(Rand(0,2))
			p_add(0,0,0,Cp_flash,Rnd(0.1,0.3),Rnd(1))
			EntityColor TCp\h,255,255,255
			EntityBlend TCp\h,3
			If coop_mode=1 And coop_suppress=0 Then coop_bcast_fx_thunder()
'@ "thunder sync"

Replace-Once "includes\parser_commands.bb" @'
			p_add(0,0,0,Cp_flash,flashspeed#,flasha#)
			;DebugLog "Flash "+flashspeed#+" / "+flasha#
			EntityColor TCp\h,r,g,b
'@ @'
			p_add(0,0,0,Cp_flash,flashspeed#,flasha#)
			;DebugLog "Flash "+flashspeed#+" / "+flasha#
			EntityColor TCp\h,r,g,b
			If coop_mode=1 And coop_suppress=0 Then coop_bcast_fx_flash(r,g,b,flashspeed#,flasha#)
'@ "flash sync"

Replace-Once "includes\parser_commands.bb" @'
			ElseIf in_scriptblur#>Cpeakblur# Then
				in_scriptblur=Cpeakblur#
			EndIf
'@ @'
			ElseIf in_scriptblur#>Cpeakblur# Then
				in_scriptblur=Cpeakblur#
			EndIf
			If coop_mode=1 Then coop_bcast_fx_blur(in_scriptblur#)
'@ "blur sync"

Write-Host "`nALL CUTSCENE & CAMPAIGN HOOKS APPLIED!"
