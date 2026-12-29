$ErrorActionPreference = "Stop"
$ROOT = "D:\work\Stranded2-Coop\source"
$enc = [System.Text.Encoding]::GetEncoding(1252)

function Read-BB([string]$rel) {
    return [System.IO.File]::ReadAllText((Join-Path $ROOT $rel), $enc)
}

function Write-BB([string]$rel, [string]$text) {
    [System.IO.File]::WriteAllText((Join-Path $ROOT $rel), $text, $enc)
}

function Replace-Once([string]$rel, [string]$old, [string]$new, [string]$label) {
    $src = Read-BB $rel
    $oldC = $old.Replace("`r`n", "`n").Replace("`n", "`r`n")
    $newC = $new.Replace("`r`n", "`n").Replace("`n", "`r`n")

    if ($src.Contains($newC) -and -not $src.Contains($oldC)) {
        Write-Host "SKIP (already patched): $rel [$label]"
        return
    }
    $idx = $src.IndexOf($oldC, [System.StringComparison]::Ordinal)
    if ($idx -ge 0) {
        $idx2 = $src.IndexOf($oldC, $idx + 1, [System.StringComparison]::Ordinal)
        if ($idx2 -ge 0) { throw "AMBIGUOUS CRLF match in $rel [$label]" }
        $src = $src.Substring(0, $idx) + $newC + $src.Substring($idx + $oldC.Length)
        Write-BB $rel $src
        Write-Host "PATCHED: $rel [$label]"
        return
    }
    $oldL = $old.Replace("`r`n", "`n")
    $newL = $new.Replace("`r`n", "`n")
    $idx = $src.IndexOf($oldL, [System.StringComparison]::Ordinal)
    if ($idx -lt 0) { throw "FAILED match in $rel [$label]:`n$($old.Substring(0, [Math]::Min(180, $old.Length)))" }
    $idx2 = $src.IndexOf($oldL, $idx + 1, [System.StringComparison]::Ordinal)
    if ($idx2 -ge 0) { throw "AMBIGUOUS LF match in $rel [$label]" }
    $src = $src.Substring(0, $idx) + $newL + $src.Substring($idx + $oldL.Length)
    Write-BB $rel $src
    Write-Host "PATCHED: $rel [$label]"
}

# 1. StrandedII.bb
Replace-Once "StrandedII.bb" 'Const Cversion$="1.0.0.1"' 'Const Cversion$="1.0.0.1 | LAN Co-op"' "version"
Replace-Once "StrandedII.bb" 'Include "includes\prepare.bb"' "Include `"includes\prepare.bb`"`nInclude `"includes\coop.bb`"" "include coop"
Replace-Once "StrandedII.bb" "menu_start()" "coop_init()`nmenu_start()`ncoop_auto_start()" "coop init and auto start"
Replace-Once "StrandedII.bb" "e_clear()`nEndGraphics()" "coop_shutdown()`ne_clear()`nEndGraphics()" "coop shutdown"

# 2. load_commandline.bb
Replace-Once "includes\load_commandline.bb" @'
					;setup
					Case "-setup"
						setupmods=1
						pp=pp+Len(cmd$)
'@ @'
					;setup
					Case "-setup"
						setupmods=1
						pp=pp+Len(cmd$)
					;coop_host
					Case "-coop_host"
						coop_auto_host=1
						pp=pp+Len(cmd$)
					;coop_log
					Case "-coop_log"
						coop_log_enabled=1
						pp=pp+Len(cmd$)
					;coop_join
					Case "-coop_join"
						pp=pp+Len(cmd$)
						While pp<=plen And Mid(set_cmd$,pp,1)=" "
							pp=pp+1
						Wend
						Local jstart=pp
						While pp<=plen And Mid(set_cmd$,pp,1)<>" "
							pp=pp+1
						Wend
						coop_auto_join$=Mid(set_cmd$,jstart,pp-jstart)
						coop_target_ip$=coop_auto_join$
					;coop_port
					Case "-coop_port"
						pp=pp+Len(cmd$)
						While pp<=plen And Mid(set_cmd$,pp,1)=" "
							pp=pp+1
						Wend
						Local pstart=pp
						While pp<=plen And Mid(set_cmd$,pp,1)<>" "
							pp=pp+1
						Wend
						coop_port=Int(Mid(set_cmd$,pstart,pp-pstart))
						coop_target_port=coop_port
					;coop_name
					Case "-coop_name"
						pp=pp+Len(cmd$)
						While pp<=plen And Mid(set_cmd$,pp,1)=" "
							pp=pp+1
						Wend
						Local nstart=pp
						While pp<=plen And Mid(set_cmd$,pp,1)<>" "
							pp=pp+1
						Wend
						coop_name$=Mid(set_cmd$,nstart,pp-nstart)
					;coop_map
					Case "-coop_map"
						pp=pp+Len(cmd$)
						While pp<=plen And Mid(set_cmd$,pp,1)=" "
							pp=pp+1
						Wend
						Local mstart=pp
						While pp<=plen And Mid(set_cmd$,pp,1)<>" "
							pp=pp+1
						Wend
						coop_world_type=1
						coop_world_path$=Mid(set_cmd$,mstart,pp-mstart)
'@ "coop CLI flags"

# 3. game.bb
Replace-Once "includes\game.bb" "`t;Interface`n`tinterface()" "`t;Co-op Network Sync`n`tcoop_update()`n`t`n`t;Interface`n`tinterface()`n`tcoop_render()" "game loop coop hooks"

# 4. menu.bb
Replace-Once "includes\menu.bb" "`t`t;Credits`n`t`tCase Cmenu_credits`n`t`t`tin_input(0)=set_scry" "`t`t;LAN Co-op`n`t`tCase Cmenu_coop,Cmenu_coop_host,Cmenu_coop_join`n`t`t`tcoop_menu_enter(m_menu)`n`t`t`t`n`t`t;Credits`n`t`tCase Cmenu_credits`n`t`t`tin_input(0)=set_scry" "menu_set coop"
Replace-Once "includes\menu.bb" "`t;Input`n`tgetinput()" "`t;Co-op Network Pump`n`tcoop_update()`n`t`n`t;Input`n`tgetinput()" "menu coop_update"
Replace-Once "includes\menu.bb" @'
			;Multiplayer
			If game_m_multiplayer=1 Then
				If gui_button(5,5+y,sm$(43)) Then menu_set(Cmenu_mp)
				y=y+50
			EndIf
'@ @'
			;LAN Co-op
			If gui_button(5,5+y,"LAN Co-op") Then menu_set(Cmenu_coop)
			y=y+50
'@ "main menu coop button"
Replace-Once "includes\menu.bb" "`t`t;Credits`n`t`tCase Cmenu_credits`t" "`t`t;LAN Co-op`n`t`tCase Cmenu_coop,Cmenu_coop_host,Cmenu_coop_join`n`t`t`tcoop_menu_draw()`n`t`t`t`n`t`t;Credits`n`t`tCase Cmenu_credits`t" "menu draw coop"

# 5. e_save_map.bb
Replace-Once "includes\e_save_map.bb" "Function save_map(path$,mode$,pw$,s_skills=1,s_items=1,s_vars=1,s_diary=1,s_states=1,s_locks=1)" "Function save_map(path$,mode$,pw$,s_skills=1,s_items=1,s_vars=1,s_diary=1,s_states=1,s_locks=1,silent=0)" "save_map silent param"
$sm = Read-BB "includes\e_save_map.bb"
if (-not $sm.Contains("If silent=0 Then bmpf_loadscreen(")) {
    $sm = $sm.Replace("bmpf_loadscreen(", "If silent=0 Then bmpf_loadscreen(")
    Write-BB "includes\e_save_map.bb" $sm
    Write-Host "PATCHED: includes\e_save_map.bb [silent loadscreens]"
}

# 6. e_environment.bb
Replace-Once "includes\e_environment.bb" "`t`tIf Not map_freezetime Then" "`t`tIf (Not map_freezetime) And coop_mode<>2 Then" "client skips local clock"

# 7. cull.bb
Replace-Once "includes\cull.bb" @'
				;Hide at large Distance
				If EntityDistance(TCunit\h,cam)>Dunit_afc(TCunit\typ) Then
					HideEntity TCunit\h
				;Show at short Distance
				Else
					cv=cv+1
					ShowEntity TCunit\h
					If g_unpaused Then update_unit()
				EndIf
'@ @'
				;Remote players are always shown & controlled by network sync
				If coop_mode<>0 And TCunit\id<100 Then
					ShowEntity TCunit\h
					ShowEntity TCunit\mh
					cv=cv+1
				;Hide at large Distance
				ElseIf EntityDistance(TCunit\h,cam)>Dunit_afc(TCunit\typ) Then
					HideEntity TCunit\h
					If coop_mode=1 And g_unpaused And TCunit\id>=100 Then
						If coop_near_any_player(TCunit\h,950.0) Then update_unit()
					EndIf
				;Show at short Distance
				Else
					cv=cv+1
					ShowEntity TCunit\h
					If g_unpaused And coop_mode<>2 Then update_unit()
				EndIf
'@ "cull unit AI host-authoritative"

# 8. game_input.bb
Replace-Once "includes\game_input.bb" "If Tstate\parent_id=1 Then" "If Tstate\parent_id=g_player Then" "speed state g_player"

# 9. handle_objects.bb
Replace-Once "includes\handle_objects.bb" "`t;Okay`n`tTCobject.Tobject=Tobject`nEnd Function" "`t;Okay`n`tTCobject.Tobject=Tobject`n`tIf coop_mode=1 And coop_suppress=0 Then coop_bcast_obj_add(Tobject)`nEnd Function" "set_object broadcast"
Replace-Once "includes\handle_objects.bb" "`t`t`t;Delete`n`t`t`tDelete Tobject`n`t`t`t;Childs`n`t`t`tIf childs Then free_childs(Cclass_object,id)" "`t`t`t;Delete`n`t`t`tDelete Tobject`n`t`t`tIf coop_mode=1 And coop_suppress=0 Then coop_bcast_obj_free(id)`n`t`t`t;Childs`n`t`t`tIf childs Then free_childs(Cclass_object,id)" "free_object broadcast"
Replace-Once "includes\handle_objects.bb" "Function damage_object(damage#,kill=0,pickcords=0)`n`t;Decrease Health" @'
Function damage_object(damage#,kill=0,pickcords=0)
	If coop_mode=2 And coop_suppress=0 Then
		coop_req_dmg_obj(TCobject\id,damage#,kill,pickcords,in_px#,in_py#,in_pz#)
		If pickcords=1 Then
			material_fx(in_px#,in_py#,in_pz#,Dobject_mat(TCobject\typ))
		ElseIf pickcords=0
			material_fx(EntityX(TCobject\h),EntityY(TCobject\h),EntityZ(TCobject\h),Dobject_mat(TCobject\typ))
		EndIf
		Return 1
	EndIf
	;Decrease Health
'@ "damage_object client RPC"

# 10. handle_units.bb
Replace-Once "includes\handle_units.bb" "`t;Okay`n`tTCunit.Tunit=Tunit`nEnd Function" "`t;Okay`n`tTCunit.Tunit=Tunit`n`tIf coop_mode=1 And coop_suppress=0 Then coop_bcast_unit_add(Tunit)`nEnd Function" "set_unit broadcast"
Replace-Once "includes\handle_units.bb" "`t`t`tIf Tunit\vh<>0 Then FreeEntity Tunit\vh`n`t`t`tDelete Tunit`n`t`t`t;Ok" "`t`t`tIf Tunit\vh<>0 Then FreeEntity Tunit\vh`n`t`t`tDelete Tunit`n`t`t`tIf coop_mode=1 And coop_suppress=0 Then coop_bcast_unit_free(id)`n`t`t`t;Ok" "free_unit broadcast"
Replace-Once "includes\handle_units.bb" "Function hurt_unit(damage#,kill=0,pickcords=0)`n`t;Decrase Health" @'
Function hurt_unit(damage#,kill=0,pickcords=0)
	If coop_mode=2 And coop_suppress=0 And TCunit\id<>g_player Then
		coop_req_dmg_unit(TCunit\id,damage#,kill,pickcords,in_px#,in_py#,in_pz#)
		If pickcords=1 Then
			material_fx(in_px#,in_py#,in_pz#,Dunit_mat(TCunit\typ))
		ElseIf pickcords=0
			material_fx(EntityX(TCunit\h),EntityY(TCunit\h)+Dunit_eyes#(TCunit\typ),EntityZ(TCunit\h),Dunit_mat(TCunit\typ))
		EndIf
		Return 1
	EndIf
	If coop_mode=1 And coop_suppress=0 And TCunit\id<100 And TCunit\id<>g_player Then
		Local ctp.Tcoop_peer=coop_find_peer_by_id(TCunit\id)
		If ctp<>Null Then
			coop_msg_begin(CMSG_PLAYER_DAMAGE)
			coop_w_float(damage#)
			coop_w_byte(kill)
			coop_msg_send(ctp)
		EndIf
		Return 1
	EndIf
	;Decrase Health
'@ "hurt_unit coop authority"
Replace-Once "includes\handle_units.bb" "`t`t`t;Health Max`n`t`t`tTkill\health_max#=0`n`t`tEndIf`n`t`ttmp_kill=1" "`t`t`t;Health Max`n`t`t`tTkill\health_max#=0`n`t`t`tIf coop_mode=1 And coop_suppress=0 Then coop_bcast_unit_kill(Tkill\id)`n`t`tEndIf`n`t`ttmp_kill=1" "kill_unit broadcast"

# 11. handle_items.bb
Replace-Once "includes\handle_items.bb" @'
	;Add at End
	If id=-1 Then
		item_serial=item_serial+1
		id=item_serial
	EndIf
'@ @'
	;Add at End
	If id=-1 Then
		If coop_mode=2 And coop_suppress=0 Then
			id=coop_alloc_local_item_id()
		Else
			item_serial=item_serial+1
			id=item_serial
		EndIf
	EndIf
'@ "set_item partitioned ID"
Replace-Once "includes\handle_items.bb" "`t;Okay`n`tTCitem.Titem=Titem`n`tReturn id" "`t;Okay`n`tTCitem.Titem=Titem`n`tIf coop_mode=1 And coop_suppress=0 Then coop_bcast_item_add(Titem)`n`tReturn id" "set_item broadcast"
Replace-Once "includes\handle_items.bb" @'
			If count=-1 Or count>=Titem\count Then
				;Childs
				free_childs(Cclass_item,id)
				;Delete
				If Titem\h<>0 Then FreeEntity Titem\h
				Delete Titem
				;Ok
				Return 1
			Else
				Titem\count=Titem\count-count
				Return 1
			EndIf
'@ @'
			Local _it_was_world=(Titem\parent_class<>Cclass_unit Or Titem\parent_id>=100)
			If count=-1 Or count>=Titem\count Then
				;Childs
				free_childs(Cclass_item,id)
				;Delete
				If Titem\h<>0 Then FreeEntity Titem\h
				Delete Titem
				If coop_mode=1 And coop_suppress=0 And _it_was_world Then coop_bcast_item_free(id,-1)
				;Ok
				Return 1
			Else
				Titem\count=Titem\count-count
				If coop_mode=1 And coop_suppress=0 And _it_was_world Then coop_bcast_item_free(id,count)
				Return 1
			EndIf
'@ "free_item broadcast"
Replace-Once "includes\handle_items.bb" @'
			;Count Stuff
			If count<Titem\count Then
				;Decrease Count of stored Item and create new, unstored Item
				Titem\count=Titem\count-count
				set_item(-1,Titem\typ,x#,y#,z#,count)
			Else
				;Just unstore the Item completely
				Titem\parent_class=0
				Titem\parent_id=0
				Titem\parent_mode=0
				Titem\if_sel=0
				Titem\phy_fall=gt
				Titem\phy_pause=0
				PositionEntity Titem\h,x#,y#,z#
				ShowEntity Titem\h
				TCitem.Titem=Titem
			EndIf
'@ @'
			;Client dropping own inventory item -> ask host to spawn canonical world item
			If coop_mode=2 And coop_suppress=0 And Titem\parent_class=Cclass_unit And Titem\parent_id=g_player Then
				Local _dt=Titem\typ
				Local _dc=count
				If _dc>Titem\count Then _dc=Titem\count
				coop_req_drop(_dt,_dc,x#,y#,z#)
				free_item(id,_dc)
				Return 1
			EndIf
			;Count Stuff
			If count<Titem\count Then
				;Decrease Count of stored Item and create new, unstored Item
				Titem\count=Titem\count-count
				set_item(-1,Titem\typ,x#,y#,z#,count)
			Else
				;Just unstore the Item completely
				Local _was_p=(Titem\parent_class=Cclass_unit And Titem\parent_id<100)
				Titem\parent_class=0
				Titem\parent_id=0
				Titem\parent_mode=0
				Titem\if_sel=0
				Titem\phy_fall=gt
				Titem\phy_pause=0
				PositionEntity Titem\h,x#,y#,z#
				ShowEntity Titem\h
				TCitem.Titem=Titem
				If coop_mode=1 And coop_suppress=0 And _was_p Then coop_bcast_item_add(Titem)
			EndIf
'@ "unstore_item coop drop"
Replace-Once "includes\handle_items.bb" @'
			;Turn Object when stored Outside
			If parentmode=Cpm_out Then
				RotateEntity Titem\h,-90,Rand(360),0
				TCitem.Titem=Titem
			EndIf
			
			Return 1
'@ @'
			;Turn Object when stored Outside
			If parentmode=Cpm_out Then
				RotateEntity Titem\h,-90,Rand(360),0
				TCitem.Titem=Titem
			EndIf
			If coop_mode=1 And coop_suppress=0 And parentclass=Cclass_object Then
				coop_bcast_item_store_obj(Titem,parentid,parentmode,EntityX(Titem\h),EntityY(Titem\h),EntityZ(Titem\h))
			EndIf
			
			Return 1
'@ "store_item broadcast object storage"
Replace-Once "includes\handle_items.bb" @'
							If EntityDistance(Tmerge\h,Titem\h)<=mergerange# Then
								;Add Count from merged Item to Item
								Titem\count=Titem\count+Tmerge\count
								;Delete merged Item
								free_item(Tmerge\id,-1)
								;Increase Mergecount for Return
								mergecount=mergecount+1
							EndIf
'@ @'
							If EntityDistance(Tmerge\h,Titem\h)<=mergerange# Then
								;Add Count from merged Item to Item
								Titem\count=Titem\count+Tmerge\count
								If coop_mode=1 And coop_suppress=0 Then coop_bcast_item_count(Titem\id,Titem\count)
								;Delete merged Item
								free_item(Tmerge\id,-1)
								;Increase Mergecount for Return
								mergecount=mergecount+1
							EndIf
'@ "merge_item count sync"
Replace-Once "includes\handle_items.bb" "Function merge_item(id,mergerange#=30.)`n`tLocal mergecount=0" "Function merge_item(id,mergerange#=30.)`n`tIf coop_mode=2 Then Return 0`n`tLocal mergecount=0" "merge_item host-only"
Replace-Once "includes\handle_items.bb" "Function damage_item(damage#,kill=0,pickcords=0)`n`t;FX" "Function damage_item(damage#,kill=0,pickcords=0)`n`tIf coop_mode=2 And coop_suppress=0 Then`n`t`tcoop_req_dmg_item(TCitem\id,damage#,kill)`n`t`tReturn 1`n`tEndIf`n`t;FX" "damage_item client RPC"
Replace-Once "includes\handle_items.bb" "`tIf p_skipevent=1 Then Return -2`n`t`n`t;Store!" @'
	If p_skipevent=1 Then Return -2
	
	;Co-op client chest/object exchange RPCs
	If coop_mode=2 And coop_suppress=0 Then
		If TCitem\parent_class=Cclass_unit And TCitem\parent_id=g_player And class=Cclass_object Then
			coop_req_store_obj(id,TCitem\typ,count)
			free_item(TCitem\id,count)
			Return 1
		ElseIf TCitem\parent_class=Cclass_object And class=Cclass_unit And id=g_player Then
			coop_req_take_obj(TCitem\parent_id,TCitem\id,count)
			Return 1
		EndIf
	EndIf
	
	;Store!
'@ "exchange_item client RPC"

# 12. handle_states.bb
Replace-Once "includes\handle_states.bb" "`t;Okay`n`tReturn 1`nEnd Function`n`n`n;## Alter State Look by its values" "`tIf coop_mode=1 And coop_suppress=0 Then coop_bcast_state_set(typ,parent_class,parent_id,TCstate\value,TCstate\value_f#)`n`t;Okay`n`tReturn 1`nEnd Function`n`n`n;## Alter State Look by its values" "set_state broadcast"
Replace-Once "includes\handle_states.bb" "`t`t`t`t`t;Delete`n`t`t`t`t`tDelete Tstate" "`t`t`t`t`t;Delete`n`t`t`t`t`tDelete Tstate`n`t`t`t`t`tIf coop_mode=1 And coop_suppress=0 Then coop_bcast_state_free(typ,parent_class,parent_id)" "free_state broadcast"

# 13. game_functions.bb
Replace-Once "includes\game_functions.bb" @'
				stored=store_item(x,Cclass_unit,g_player)
				count=countstored_items(Cclass_unit,g_player,itemtyp,0)
				If stored<>0 Then
					p_add2d(set_scrx/2,set_scry/2,-2,itemtyp)
					if_msg(ss$(sm$(180),Ditem_name$(itemtyp),(count-oldcount)) ,Cbmpf_green)
					sfx sfx_collect
				Else
					if_msg(sm$(181),Cbmpf_red)
					sfx sfx_fail
					speech("nospace")
				EndIf
'@ @'
				If coop_mode=2 Then
					Local _pfree=capacity(Cclass_unit,g_player,g_cplayer\typ)
					If _pfree>=Ditem_weight(itemtyp) Then
						coop_req_pickup(x)
					Else
						if_msg(sm$(181),Cbmpf_red)
						sfx sfx_fail
						speech("nospace")
					EndIf
				Else
					stored=store_item(x,Cclass_unit,g_player)
					count=countstored_items(Cclass_unit,g_player,itemtyp,0)
					If stored<>0 Then
						p_add2d(set_scrx/2,set_scry/2,-2,itemtyp)
						if_msg(ss$(sm$(180),Ditem_name$(itemtyp),(count-oldcount)) ,Cbmpf_green)
						sfx sfx_collect
					Else
						if_msg(sm$(181),Cbmpf_red)
						sfx sfx_fail
						speech("nospace")
					EndIf
				EndIf
'@ "game_use ground pickup"
Replace-Once "includes\game_functions.bb" @'
									stored=store_item(x2,Cclass_unit,g_player)
									count=countstored_items(Cclass_unit,g_player,itemtyp,0)
									If stored<>0 Then
										p_add2d(set_scrx/2,set_scry/2,-2,itemtyp)
										if_msg(ss$(sm$(180),Ditem_name$(itemtyp),(count-oldcount)),Cbmpf_green)
										sfx sfx_collect
									Else
										if_msg(sm$(181),Cbmpf_red)
										sfx sfx_fail
									EndIf
'@ @'
									If coop_mode=2 Then
										Local _pfree2=capacity(Cclass_unit,g_player,g_cplayer\typ)
										If _pfree2>=Ditem_weight(itemtyp) Then
											coop_req_pickup(x2)
										Else
											if_msg(sm$(181),Cbmpf_red)
											sfx sfx_fail
										EndIf
									Else
										stored=store_item(x2,Cclass_unit,g_player)
										count=countstored_items(Cclass_unit,g_player,itemtyp,0)
										If stored<>0 Then
											p_add2d(set_scrx/2,set_scry/2,-2,itemtyp)
											if_msg(ss$(sm$(180),Ditem_name$(itemtyp),(count-oldcount)),Cbmpf_green)
											sfx sfx_collect
										Else
											if_msg(sm$(181),Cbmpf_red)
											sfx sfx_fail
										EndIf
									EndIf
'@ "game_use tree pickup"
Replace-Once "includes\game_functions.bb" "Function game_sleep()`n`t;Script Event Sleep" "Function game_sleep()`n`tIf coop_mode=2 Then`n`t`tcoop_req_sleep()`n`t`tReturn 1`n`tEndIf`n`t;Script Event Sleep" "game_sleep client RPC"
Replace-Once "includes\game_functions.bb" "Function game_attack1()`n`tcon_unit(g_player)" "Function game_attack1()`n`tcon_unit(g_player)`n`tIf coop_mode<>0 Then coop_send_attack(TCunit\player_weapon)" "game_attack1 sync"

# 14. game_weapons.bb
Replace-Once "includes\game_weapons.bb" @'
		If gotammo Then 
			pro_add(player,TCunit\player_ammo,EntityPitch(cam),EntityYaw(cam))
			pro_ini()
			Return 1
'@ @'
		If gotammo Then 
			pro_add(player,TCunit\player_ammo,EntityPitch(cam),EntityYaw(cam))
			pro_ini()
			If coop_mode<>0 And coop_suppress=0 Then coop_send_projectile(TCunit\player_ammo,EntityPitch(cam),EntityYaw(cam),EntityX(cam),EntityY(cam),EntityZ(cam))
			Return 1
'@ "distance projectile sync"
Replace-Once "includes\game_weapons.bb" "`t`t`t`t`t`tpro_add(player,TCunit\player_weapon,EntityPitch(cam),EntityYaw(cam))`n`t`t`t`t`t`tpro_ini()" "`t`t`t`t`t`tpro_add(player,TCunit\player_weapon,EntityPitch(cam),EntityYaw(cam))`n`t`t`t`t`t`tpro_ini()`n`t`t`t`t`t`tIf coop_mode<>0 And coop_suppress=0 Then coop_send_projectile(TCunit\player_weapon,EntityPitch(cam),EntityYaw(cam),EntityX(cam),EntityY(cam),EntityZ(cam))" "selfthrow projectile sync"

# 15. game_build.bb
Replace-Once "includes\game_build.bb" "Function game_buildplace(x#,z#,yaw#,typ)`n`t;Event: on:build_start" "Function game_buildplace(x#,z#,yaw#,typ)`n`tIf coop_mode=2 And coop_suppress=0 Then`n`t`tcoop_req_buildplace(x#,z#,yaw#,typ)`n`t`tReturn 1`n`tEndIf`n`t;Event: on:build_start" "game_buildplace client RPC"
Replace-Once "includes\game_build.bb" "`t`tset_state(Cstate_buildplace,Cclass_object,tmpbuildplaceid)`n`t`tTCstate\value=typ" "`t`tset_state(Cstate_buildplace,Cclass_object,tmpbuildplaceid)`n`t`tTCstate\value=typ`n`t`tIf coop_mode=1 And coop_suppress=0 Then coop_bcast_state_set(Cstate_buildplace,Cclass_object,tmpbuildplaceid,typ,0)" "buildplace state value sync"
Replace-Once "includes\game_build.bb" "`t`t`tset_state(Cstate_link,Cclass_object,space_objectid)`n`t`t`tTCstate\value=tmpbuildplaceid" "`t`t`tset_state(Cstate_link,Cclass_object,space_objectid)`n`t`t`tTCstate\value=tmpbuildplaceid`n`t`t`tIf coop_mode=1 And coop_suppress=0 Then coop_bcast_state_set(Cstate_link,Cclass_object,space_objectid,tmpbuildplaceid,0)" "buildplace link value sync"
Replace-Once "includes\game_build.bb" @'
								If get_stored_item(Tbui\typ,Cclass_unit,g_player) Then
									free_item(TCitem\id,1)
									set_item(-1,Tbui\typ)
									p_add2d(set_scrx/2,set_scry/2,-2,Tbui\typ)
									store_item(TCitem\id,Cclass_object,Tobject\id)
'@ @'
								If get_stored_item(Tbui\typ,Cclass_unit,g_player) Then
									If coop_mode=2 Then
										free_item(TCitem\id,1)
										coop_req_build_add(Tobject\id,Tbui\typ)
										p_add2d(set_scrx/2,set_scry/2,-2,Tbui\typ)
									Else
										free_item(TCitem\id,1)
										set_item(-1,Tbui\typ)
										p_add2d(set_scrx/2,set_scry/2,-2,Tbui\typ)
										store_item(TCitem\id,Cclass_object,Tobject\id)
									EndIf
'@ "game_build client item add RPC"

# 16. interface.bb
Replace-Once "includes\interface.bb" @'
					;Chat
					If in_keyhit(Ckey_chat) Then
						in_chat$=ntrim$(in_chat$)
						in_lastchat$=in_chat$
						If udp<>0 Then
							If Len(in_chat$)>0 Then
								;Send
								If m_section=Csection_game_mp Then
									For Tudp_con.Tudp_con=Each Tudp_con
										udp_send(Tudp_con\ip,Tudp_con\port,100,1)
										udp_w_byte(1)
										udp_w_byte(g_player)
										udp_w_txt(in_chat$)
									Next
								EndIf
								;Local Say
								con_unit(g_player)
								if_msg(TCunit\player_name$+": "+in_chat$,0,Cchatshow)
							EndIf
						EndIf
'@ @'
					;Chat
					If in_keyhit(Ckey_chat) Then
						in_chat$=ntrim$(in_chat$)
						in_lastchat$=in_chat$
						If coop_mode<>0 Then
							If Len(in_chat$)>0 Then
								coop_send_chat(in_chat$)
								if_msg(coop_name$+": "+in_chat$,0,Cchatshow)
							EndIf
						ElseIf udp<>0 Then
							If Len(in_chat$)>0 Then
								con_unit(g_player)
								if_msg(TCunit\player_name$+": "+in_chat$,0,Cchatshow)
							EndIf
						EndIf
'@ "interface coop chat"
Replace-Once "includes\interface.bb" @'
						If get_state(Cstate_invulnerability,Cclass_unit,1)=0 Then
							set_state(Cstate_invulnerability,Cclass_unit,1)
						Else
							free_state(Cstate_invulnerability,Cclass_unit,1)
						EndIf
						If con_unit(1) Then
'@ @'
						If get_state(Cstate_invulnerability,Cclass_unit,g_player)=0 Then
							set_state(Cstate_invulnerability,Cclass_unit,g_player)
						Else
							free_state(Cstate_invulnerability,Cclass_unit,g_player)
						EndIf
						If con_unit(g_player) Then
'@ "interface debug revive g_player"
Replace-Once "includes\interface.bb" "`t`t`t`t`t`tIf con_unit(1) Then`n`t`t`t`t`t`t`tTCunit\hunger#=0" "`t`t`t`t`t`tIf con_unit(g_player) Then`n`t`t`t`t`t`t`tTCunit\hunger#=0" "interface debug reset g_player"
Replace-Once "includes\interface.bb" "`t`t`t`t`t`t`t`tIf Tstate\parent_id=1 Then`n`t`t`t`t`t`t`t`t`tfree_state(Tstate\typ,Cclass_unit,1)" "`t`t`t`t`t`t`t`tIf Tstate\parent_id=g_player Then`n`t`t`t`t`t`t`t`t`tfree_state(Tstate\typ,Cclass_unit,g_player)" "interface debug states g_player"

Write-Host "`nALL HOOKS APPLIED SUCCESSFULLY!"
