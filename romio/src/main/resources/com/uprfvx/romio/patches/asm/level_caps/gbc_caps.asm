; Level Caps for Generations 1 and 2. Built by generate_gbc.py, which defines every
; address used here. FVX relocates the blocks "caps", "exp" and "candy" within their banks.
;
; The cap comes from the next Gym Leader in badge order, then the last Elite Four member
; and the Champion. In Gen 2, it then comes from the Kanto Gym Leaders and Red.

DEF MAX_LEVEL EQU 100
DEF NUM_GROWTH_RATES EQU 6
DEF ROW_LENGTH EQU 2 + 3 * NUM_GROWTH_RATES

; Compare c:d:e with the big-endian value ending at HRAM address \1. Carry means less.
; Clobbers a and b.
MACRO compare_cde_with_hram
	ldh a, [\1]
	ld b, a
	ld a, e
	sub b
	ldh a, [\1 - 1]
	ld b, a
	ld a, d
	sbc b
	ldh a, [\1 - 2]
	ld b, a
	ld a, c
	sbc b
ENDM

; Call a routine in the block "caps" from another bank. It may return values in de.
MACRO farcall_caps
	ld hl, \1
IF GEN == 1
	ld b, CAPS_BANK
	call Bankswitch
ELSE
	ld a, CAPS_BANK
	rst FarCall
ENDC
ENDM

; Badge bit, level, and the big-endian EXP for that level in each growth rate. FVX fills in
; the levels and EXP when it saves the ROM.
MACRO cap_row
	db \1, MAX_LEVEL
	ds 3 * NUM_GROWTH_RATES, 0
ENDM

SECTION "caps", ROMX[CAPS], BANK[CAPS_BANK]
CapTable:
	FOR i, 1, 9
		cap_row 1 << BADGE_BIT_{d:i}
	ENDR
	cap_row 0 ; last Elite Four member
ChampionCap:
	cap_row 0
IF GEN == 2
KantoCapTable:
	FOR i, 8
		cap_row 1 << i
	ENDR
	cap_row 0 ; Red
ENDC

; Return the cap in a, and its address in hl unless it is MAX_LEVEL. Clobbers c.
GetCap:
	push de
IF GEN == 1
	ld a, [wNumHoFTeams]
	and a
	jr z, .beforeHallOfFame
ELSE
	ld a, [wStatusFlags]
	bit 6, a ; STATUSFLAGS_HALL_OF_FAME_F
	jr z, .beforeHallOfFame
; Red leaves when beaten, but each visit to the Hall of Fame brings him back. Remember the
; win in an unused event flag, so that a rematch with the Elite Four changes nothing.
	ld hl, wEventFlags + EVENT_RED_BEATEN / 8
	bit EVENT_RED_BEATEN % 8, [hl]
	jr nz, .noCap
	ld a, [wEventFlags + EVENT_RED_IN_MT_SILVER / 8]
	bit EVENT_RED_IN_MT_SILVER % 8, a ; set while he is gone
	jr z, .kanto
	set EVENT_RED_BEATEN % 8, [hl]
ENDC
.noCap
	pop de
	ld a, MAX_LEVEL
	ret

IF GEN == 2
.kanto
	ld hl, KantoCapTable
	ld a, [wBadges + 1]
	jr .findBadge
ENDC

.beforeHallOfFame
	ld hl, CapTable
	ld a, [wBadges]
	cp $ff
	jr nz, .findBadge
	ld a, [wEventFlags + EVENT_BEAT_ELITE_4 / 8]
	bit EVENT_BEAT_ELITE_4 % 8, a
	ld a, $ff
	jr z, .findBadge
	ld hl, ChampionCap + 1
	jr .found

; Find the first row whose badge is missing from a. The last row has no badge.
.findBadge
	ld c, a
	ld de, ROW_LENGTH - 1
.loop
	ld a, [hli]
	and c
	jr z, .found
	add hl, de
	jr .loop

.found
	pop de
	ld a, [hl]
	ret

; For other banks. Preserves d.
GetCapInE:
	call GetCap
	ld e, a
	ret

; Called for each step with a Pokemon in the Day Care. Carry means that it may gain EXP.
; Gen 2 passes its struct in de.
DayCareStep:
IF GEN == 2
	ld hl, 31 ; MON_LEVEL
	add hl, de
	ld a, [hl]
	cp MAX_LEVEL
	ret nc
ENDC
	call GetCap
	cp MAX_LEVEL
	ccf
	ret c
; Look the EXP up, since calculating it would take half a frame or more.
	inc hl
	ld a, [wCurSpecies]
	push af
IF GEN == 1
	ld a, [wDayCareMonSpecies]
ELSE
	ld a, [de]
ENDC
	ld [wCurSpecies], a
	call GetBaseData ; preserves bc, de and hl
	pop af
	ld [wCurSpecies], a
	ld a, [wGrowthRate]
	ld c, a
	add a
	add c
	ld c, a
	ld b, 0
	add hl, bc
IF GEN == 1
	ld de, wDayCareMonExp
ELSE
	push hl
	ld hl, 8 ; MON_EXP
	add hl, de
	ld d, h
	ld e, l
	pop hl
ENDC
	REPT 2
		ld a, [de]
		cp [hl]
		ret nz
		inc de
		inc hl
	ENDR
	ld a, [de]
	cp [hl]
	ret

IF GEN == 1
; a = [hl]. Zero means that the Rare Candy has no effect.
CandyHook:
	push hl
	call GetCap
	pop hl
	ld b, a
	ld a, [hl]
	cp b
	ret c ; below the cap, so not zero either
	cp a
	ret

StepHook:
	call DayCareStep
	ld hl, wDayCareMonExp + 2
	ret c
	pop hl ; leave IncrementDayCareMonExp
	ret
ELSE
StepHook1:
	ld de, wBreedMon1Species
	jr DayCareStep
StepHook2:
	ld de, wBreedMon2Species
	jr DayCareStep
ENDC
CapsEnd:

; This block shares a bank with the EXP calculations.
SECTION "exp", ROMX[EXP], BANK[EXP_BANK]
IF GEN == 1

; Replaces the level 100 calculation that follows an EXP gain. The game then limits the
; new EXP to hExperience, so return whichever is greater: the cap or the EXP before the
; gain. The second keeps an overlevelled Pokemon as it is. Also correct the gain that
; the following message prints.
Battle:
	farcall_caps GetCapInE
	ld a, e
	ld d, a
	cp MAX_LEVEL
	jp nc, CalcExperience
	call CalcExperience
	ld a, [wWhichPokemon]
	ld hl, wPartyMon1Exp + 2
	ld bc, 44 ; PARTYMON_STRUCT_LENGTH
	call AddNTimes
; c:d:e = EXP before the gain
	ld a, [wGain + GAIN_SIZE - 1]
	ld b, a
	ld a, [hld]
	sub b
	ld e, a
	ld a, [wGain + GAIN_SIZE - 2]
	ld b, a
	ld a, [hld]
	sbc b
	ld d, a
IF GAIN_SIZE == 3
	ld a, [wGain]
	ld b, a
ELSE
	ld b, 0
ENDC
	ld a, [hl]
	sbc b
	ld c, a
	compare_cde_with_hram hExperience + 2
	jr c, .room
	ld a, c
	ldh [hExperience], a
	ld a, d
	ldh [hExperience + 1], a
	ld a, e
	ldh [hExperience + 2], a
.room
; c:d:e = hExperience - c:d:e
	ldh a, [hExperience + 2]
	sub e
	ld e, a
	ldh a, [hExperience + 1]
	sbc d
	ld d, a
	ldh a, [hExperience]
	sbc c
	ld c, a
	; fallthrough

ELSE

; Runs just before the message that announces an EXP gain, and limits the gain that both
; the message and the following code read. Ends with the displaced GetNickname call.
Battle:
	call LimitGain
	ld a, [wCurPartyMon]
	ld hl, wPartyMonNicknames
	jp GetNickname

LimitGain:
	farcall_caps GetCapInE
	ld a, e
	cp MAX_LEVEL
	ret nc
	push af
	ld a, [wCurPartyMon]
	ld e, a
	ld d, 0
	ld hl, wPartySpecies
	add hl, de
	ld a, [hl]
	ld [wCurSpecies], a
	call GetBaseData
	pop de ; d = cap
	call CalcExperience
	ld a, 8 + 2 ; MON_EXP + 2
	call GetPartyParamLocation
; c:d:e = room below the cap, or zero
	ldh a, [hExperience + 2]
	sub [hl]
	ld e, a
	dec hl
	ldh a, [hExperience + 1]
	sbc [hl]
	ld d, a
	dec hl
	ldh a, [hExperience]
	sbc [hl]
	ld c, a
	jr nc, StoreSmallerGain
	xor a
	ld c, a
	ld d, a
	ld e, a
	; fallthrough

ENDC

; wGain = min(wGain, c:d:e)
StoreSmallerGain:
	ld hl, wGain + GAIN_SIZE - 1
	ld a, e
	sub [hl]
	dec hl
	ld a, d
	sbc [hl]
	ld a, c
IF GAIN_SIZE == 3
	dec hl
	sbc [hl]
ELSE
	sbc 0
ENDC
	ret nc
IF GAIN_SIZE == 3
	ld a, c
	ld [hli], a
ENDC
	ld a, d
	ld [hli], a
	ld [hl], e
	ret

; Replaces CalcLevel when the Day Care works out how much a Pokemon has grown. Return in
; d at most the cap, or the level at deposit if that was higher.
DayCareLevel:
	call CalcLevel
	farcall_caps GetCapInE
	ld a, e
	cp MAX_LEVEL
	ret nc
	ld hl, wDayCareStartLevel
	cp [hl]
	jr nc, .limit
	ld a, [hl]
.limit
	cp d
	ret nc
	ld d, a
IF GEN == 1
; This level is also read back from the EXP when the Pokemon returns to the party.
; Gen 2 recalculates the EXP from the level instead.
	call CalcExperience
	ld hl, wDayCareMonExp
	ldh a, [hExperience]
	ld [hli], a
	ldh a, [hExperience + 1]
	ld [hli], a
	ldh a, [hExperience + 2]
	ld [hl], a
ENDC
	ret
ExpEnd:

IF GEN == 2
SECTION "candy", ROMX[CANDY], BANK[CANDY_BANK]
; a = [hl]. No carry means that the Rare Candy has no effect.
CandyHook:
	push de
	push hl
	farcall_caps GetCapInE
	pop hl
	ld a, [hl]
	cp e
	pop de
	ret
CandyEnd:
ENDC

; Replacement code for each hook, at its own address.
IF GEN == 1
SECTION "hook0", ROMX[HOOK0], BANK[HOOK0_BANK]
	ld d, MAX_LEVEL
	ld hl, Battle
Hook0End:
SECTION "hook1", ROMX[HOOK1], BANK[HOOK1_BANK]
	call CandyHook
Hook1End:
SECTION "hook2", ROMX[HOOK2], BANK[HOOK2_BANK]
	call StepHook
Hook2End:
SECTION "hook3", ROMX[HOOK3], BANK[HOOK3_BANK]
	ld hl, DayCareLevel
Hook3End:
ELSE
SECTION "hook0", ROMX[HOOK0], BANK[HOOK0_BANK]
	ld hl, Battle
	ld a, EXP_BANK
	rst FarCall
	ds 3, 0
Hook0End:
SECTION "hook1", ROMX[HOOK1], BANK[HOOK1_BANK]
	call CandyHook
Hook1End:
SECTION "hook2", ROMX[HOOK2], BANK[HOOK2_BANK]
	call StepHook1
	ds 2, 0
Hook2End:
SECTION "hook3", ROMX[HOOK3], BANK[HOOK3_BANK]
	call StepHook2
	ds 2, 0
Hook3End:
SECTION "hook4", ROMX[HOOK4], BANK[HOOK4_BANK]
	ld hl, DayCareLevel
Hook4End:
SECTION "hook5", ROMX[HOOK5], BANK[HOOK5_BANK]
	ld hl, DayCareLevel
Hook5End:
ENDC
