.syntax unified
.cpu arm7tdmi
.thumb
.text
@ Return the next unbeaten gym's cap, then the last Elite Four member's, then the Champion's.
cap:
 push {r4-r7,lr}
 ldr r0, =CLEAR
 bl flag
 cmp r0, #0
 beq badges
 movs r0, #100
 pop {r4-r7,pc}
badges:
 movs r4, #0
 ldr r5, =FIRST
next:
 adds r0,r5,r4
 bl flag
 cmp r0,#0
 beq found
 adds r4,#1
 cmp r4,#8
 blo next
 @ All badges. The Elite Four flag is cleared whenever the player has to start over.
 ldr r0,=ELITE4
 bl flag
 cmp r0,#0
 beq found
 movs r4,#9
 movs r6,#CHAMPIONS @ FireRed and LeafGreen have one rival for each starter
 b teams
found:
 movs r6,#1
teams:
 @ Read the first battle's trainer record. FVX can relocate the party.
 adr r5,trainers
 lsls r4,r4,#2
 adds r5,r5,r4
 movs r0,#0
team:
 ldmia r5!,{r1}
 ldr r2,[r1,#32]
 movs r3,#255
 ands r2,r3
 cmp r2,#1
 blo invalid
 cmp r2,#6
 bhi invalid
 ldrb r3,[r1]
 movs r4,#1
 ands r3,r4
 adds r3,#1
 lsls r3,r3,#3  @ custom moves use 16 bytes per member, otherwise 8
 ldr r1,[r1,#36]
member:
 ldrh r4,[r1,#2]
 cmp r4,#100
 bhi invalid
 cmp r4,r0
 bls skip
 adds r0,r4,#0
skip:
 adds r1,r1,r3
 subs r2,#1
 bne member
 subs r6,#1
 bne team
 cmp r0,#0
 bne done
invalid:
 movs r0,#100
done:
 pop {r4-r7,pc}

@ r0 = BoxPokemon (also starts Pokemon), r1 = prospective gain.
@ Use the live species growth rate, including randomized curves.
limit:
 push {r4-r7,lr}
 adds r4,r0,#0
 adds r5,r1,#0
 bl cap
 adds r6,r0,#0
 cmp r6,#100
 beq keep
 adds r0,r4,#0
 movs r1,#11
 movs r2,#0
 bl box
 movs r1,#28
 muls r0,r1
 ldr r1,=STATS
 adds r0,r0,r1
 ldrb r0,[r0,#19]
 ldr r1,=404
 muls r0,r1
 lsls r6,r6,#2
 adds r0,r0,r6
 ldr r1,=EXP
 ldr r7,[r0,r1]
 adds r0,r4,#0
 movs r1,#25
 movs r2,#0
 bl box
 cmp r0,r7
 bhs none
 subs r7,r7,r0
 cmp r5,r7
 bls keep
 adds r0,r7,#0
 pop {r4-r7,pc}
none:
 movs r0,#0
 pop {r4-r7,pc}
keep:
 adds r0,r5,#0
 pop {r4-r7,pc}

total:
 push {r4,r5,lr}
 adds r4,r0,#0
 bl limit
 adds r5,r0,#0
 adds r0,r4,#0
 movs r1,#25
 movs r2,#0
 bl box
 adds r0,r0,r5
 pop {r4,r5,pc}

@ Restore the original link register and resume after the overwritten code.
.macro resume dest
 pop {r3}
 mov lr,r3
 ldr r3,=\dest
 bx r3
.endm
battle:
 push {r4,lr}
 ldr r0,=INDEX
.if !RS
 ldr r0,[r0]
 ldrb r0,[r0,#16]
 mov r4,r9
.else
 ldrb r0,[r0]
 mov r4,r8
.endif
 movs r1,#100
 muls r0,r1
 ldr r1,=PARTY
 adds r0,r0,r1
 ldr r1,[r4]
 bl limit
 str r0,[r4]
 pop {r4}
 pop {r1}
 mov lr,r1
 ldr r1,=TEXT
.if RS
 movs r3,#0
 movs r2,#253
 strb r2,[r1]
 ldr r0,=B_RETURN
 bx r0
.else
 movs r2,#0
 mov r12,r2
 movs r3,#253
 strb r3,[r1]
 ldr r0,=B_RETURN
 bx r0
.endif
candy:
 push {r4,lr}
 bl cap
 adds r4,r0,#0
 mov r0,r8
 movs r1,#56
 movs r2,#0
 bl mon
 cmp r0,r4
 blo under
 movs r0,#100
under:
 pop {r4}
 resume C_RETURN
step:
 push {r2,r4,lr}
.if RS
 adds r0,r5,#0
 movs r1,#136
 lsls r1,r1,#1
 adds r1,r7,r1
 adds r4,r1,r4
.else
 adds r0,r6,r4
 adds r4,r0,#0
 adds r4,#136
.endif
 ldr r1,[r4]
 adds r1,#1
 bl limit
 str r0,[r4]
 pop {r2,r4}
 resume S_RETURN
withdraw:
 push {lr}
.if RS
 adds r0,r6,#0
 movs r1,#136
 lsls r1,r1,#1
 adds r1,r5,r1
 ldr r1,[r1,r7]
.else
 adds r0,r5,#0
 adds r1,r5,#0
 adds r1,#136
 ldr r1,[r1]
.endif
 bl total
 resume W_RETURN
preview:
 push {lr}
 adds r0,r4,#0
 adds r1,r5,#0
 bl total
 resume P_RETURN
flag:
 ldr r3,=FLAG
 bx r3
box:
 ldr r3,=BOX
 bx r3
mon:
 ldr r3,=MON
 bx r3
.balign 4
trainers:
.word TRAINERS
.ltorg
