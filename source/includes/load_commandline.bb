;############################################ COMMANDLINE

set_cmd$=Trim(CommandLine())

;### Scan Commandline
Function parse_commandline()
	;Default Mod
	set_moddir$="Stranded II"
	;Locals
	Local pp=1
	Local plen
	Local cjstart,cpstart,cnstart,cmstart
	Local space
	Local cmd$,param$
	Local s$,partend
	Local inbb
	Local setupmods=0
	set_inbb=0
	plen=Len(set_cmd$)
	If plen>0 Then
		;Scan sign by sign
		While pp<plen
			s$=Mid(set_cmd$,pp,1)
			
			;Get Command Line Param introduced by "-"
			If s$="-" Then
				If Instr(set_cmd$,"-",pp+1)=0 Then
					cmd$=Mid(set_cmd$,pp,-1)
				Else
					cmd$=Mid(set_cmd$,pp,-1)
					partend=Instr(cmd$,"-",2)
					cmd$=Left(cmd$,partend-1)
				EndIf
				If Instr(cmd$," ") Then
						cmd$=Left(cmd$,Instr(cmd$," ")-1)
					EndIf
				cmd$=Trim(Lower(cmd$))
				Select cmd$
				
					;inbb
					Case "-inbb"
						con_add("COMMANDLINE: In BB IDE",Cbmpf_green):inbb=1: set_inbb=1
						pp=pp+Len(cmd$)
					;debug
					Case "-debug"
						con_add("COMMANDLINE: Debug mode is ON",Cbmpf_green):set_debug=1
						pp=pp+Len(cmd$)
					;win
					Case "-win"
						con_add("COMMANDLINE: Using windowed mode",Cbmpf_green):set_scrwin=2
						pp=pp+Len(cmd$)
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
						cjstart=pp
						While pp<=plen And Mid(set_cmd$,pp,1)<>" "
							pp=pp+1
						Wend
						coop_auto_join$=Mid(set_cmd$,cjstart,pp-cjstart)
						coop_target_ip$=coop_auto_join$
					;coop_port
					Case "-coop_port"
						pp=pp+Len(cmd$)
						While pp<=plen And Mid(set_cmd$,pp,1)=" "
							pp=pp+1
						Wend
						cpstart=pp
						While pp<=plen And Mid(set_cmd$,pp,1)<>" "
							pp=pp+1
						Wend
						coop_port=Int(Mid(set_cmd$,cpstart,pp-cpstart))
						coop_target_port=coop_port
					;coop_name
					Case "-coop_name"
						pp=pp+Len(cmd$)
						While pp<=plen And Mid(set_cmd$,pp,1)=" "
							pp=pp+1
						Wend
						cnstart=pp
						While pp<=plen And Mid(set_cmd$,pp,1)<>" "
							pp=pp+1
						Wend
						coop_name$=Mid(set_cmd$,cnstart,pp-cnstart)
					;coop_map
					Case "-coop_map"
						pp=pp+Len(cmd$)
						While pp<=plen And Mid(set_cmd$,pp,1)=" "
							pp=pp+1
						Wend
						cmstart=pp
						While pp<=plen And Mid(set_cmd$,pp,1)<>" "
							pp=pp+1
						Wend
						coop_world_type=1
						coop_world_path$=Mid(set_cmd$,cmstart,pp-cmstart)
					;-default
					Default
						con_add("COMMANDLINE: '"+cmd$+"' is no valid Command Line Parameter" ,Cbmpf_red)
						pp=pp+Len(cmd$)
				
				End Select
			;No Command - Increase Position
			Else
				pp=pp+1
			EndIf
			
		Wend
	EndIf
	;Root Dir
	If inbb=1 Then
		set_rootdir$=CurrentDir()
	Else
		set_rootdir$=SystemProperty("APPDIR")
	EndIf
	If Right(set_rootdir$,1)<>"\" Then set_rootdir$=set_rootdir$+"\"
	;Mod Dir
	If set_moddir$<>"Stranded II"
		If FileType(set_rootdir$+"mods\"+set_moddir$)<>2 Then
			con_add( "COMMANDLINE: Mod '"+set_moddir$+"' does not exist - loading Stranded II" ,Cbmpf_red)
			set_moddir$="Stranded II"
		Else
			con_add( "COMMANDLINE: Loading mod '"+set_moddir$+"'" ,Cbmpf_green)
		EndIf
	EndIf
	;Set Path
	If FileType(set_rootdir$+"mods\"+set_moddir$)<>2 Then RuntimeError("Stranded II Mod dir/game files are missing")
	ChangeDir(set_rootdir$+"mods\"+set_moddir$)
	If set_debug Then con_add("Current Dir: "+CurrentDir())
	con_add()
	;Check Mod
	If setupmods=1 Then
		If FileType(set_rootdir$+"core\mods.inf")=1 Then
			DeleteFile(set_rootdir$+"core\mods.inf")
		EndIf
	EndIf
	mod_check()
End Function

parse_commandline()