@echo off
chcp 65001 >nul
set "MBAT=%~f0"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$t=[IO.File]::ReadAllText($env:MBAT);$i=$t.IndexOf('#PS'+'START');iex $t.Substring($i)"
echo.
pause
goto :eof
::PAYLOAD-BEGIN
::UEsDBBQAAAAIAAAoIVT66lTf2AgAAPMaAAAiAAAAZmlsZXMvcHJvamVjdC9sYXVuY2hlci9zcmMvR2xvdy5jc9VZ3XLbuBW+91OczU3JWKYtJXETK07HcdZJZtatJ3a6u9N2JpAISRhTBAtAdrzZ3Pa6j9LLvWjfwX2jfgcARerP3u10t61GFkkQ5xfnfOcA3t2lU106
::UQr6SszK4UQa2qFRIRzlwlzSYOacLi0l9s8zYWSHtCFbqPHEFTdk9KzMZU4jDJ4V4iala+UmJMjqkaPriXKSxoW+Jl3SRF+BtShzqoy0NtuaWVWO6fzGOjntLzxlr4y4xuP60frae9Xf2irFVNpKDGVtRW3E1qctwmd3ly7UVO4MhIWewRiyTjh5EDXq7u/R1HaCVvSs
::/QAv2An1nvBYRr8XxUxaghNIem5sdR518sKsFAXGhyCz9Bp2H5Vq6t8EZfgzKjRcO4GIDo368+FqNijUML594xX7RGPp8Gukm5mSvoTM7G35u5lLJmmfPtPn9cRnXvV1xExa3UV64u1dIh3RQyi6juhKq5zOZoWVSYr5akQJG52daqd0mYLykLr9Fh0W451nasmZmeQA
::KSRC4sZNeJmtU0VBUxhvs2VZA60LOneySoKqueuEsYmu73J9XaZzusbjjdcRmodMQL+hLh3QXodchREmrIf6C2Rs0hcLNn0i5uEmfWJKV/W9lXv9ubcE3NG2mT9McqGvhckTLLzDX+5ol/ay7v4oDZzi64pVmr/ee8avWcCpcJPsVHxMoPMI+Rkn9J5gwoKoqMaEvmAt
::6fvvwZ1vK74d0Yu2hY2SnBDzKIiqhIerTu07YRAW9RPysUqbGLmi53EC/Bh0VWVSk1zRdiQ4aAxpXu6El7XTPm9ttVRqcmkpjxBL59I5xI2lB7d/vf3H7Q+3f7/92z//gusPD0iP2G0MPWMjqoka2oOQ9pYsMGo4IVXiuQSKdajU7YRfib2oig+yEAe89Ajg/lZbnZc6
::v+FQNHnEOT1zuGP862MtJA1FUcgAGdYPFGIgi4wuJhElnbiEfh8slBH5B6o+AmwYYemD+ZC1RRmRq5nl1QwQHNgNtSmlAVTDLLUjCsUoBb/u0aWUVS0ywOOv4AcP6PCRvtxkcshwoUqXvI5upHEHSTyE68aFPCHTmQMdiZiIshQD4GB8qoyaCgPPgAsF0+ooimYgfzbl
::LSdgYyxHnNfmHRudQBOIh9S5wLmsWk6gTev0XE7MoIb3/WHNpR3B3U4TsCILsPwQeff0yQiCMw+1KaJbZAE6+R1SchVIImjBSW05HnFAsAo6XqUXDAHdUbrw1nND4UnYnSogrKLnh9FkPGxvr1J8WhlptAJkFcwHiZgo/EAiwCWyW0sXqnJyJQxVkpOhlNd0JsvkWBfa
::ZCdGT4/MeJCwjmmSxFWBwfuPYfHj/RSO8hY+DMLDJe2g1D5pfvAMVdK1GvAnNALzWEygChY8+wYmKL75tr75WuWAwm3qQZAfeCO5f6lH0lUjF6MECTfveJwRJfoNI+H9UgqzMyjEEF0Scv/AJ9g1LKlEVbc6wiCPCkYdJ25gpmLEoStlFWKABhKFLyfltja4dxCde64L
::lb80Mzu518ddtDAH6GqesJcRcezGvfovTVP47QR1tvHbAC5Z8gHHluOfdrQGSd2nYFvnwjY9euwfffin6wuoZ+Sz9ycZxmTLEfHjtP+J4dny3bN9mLC/xynd7e3FKG38+KPCc1NY+pCch2MThmm7IC9X5AaAA+T9fCh8d+f0PwaRvLRTnUtMHWfnU619A3mKkf7yAKYs
::PGdHKI5HXBv/j1HX8N0hvQvbr6SJBGwQeOsmE0QEoE6ldQnECqgNWPqLonlMjzOETMwMCL8XgdvAAaRtmW7mNX7RuFXX/yKo6u0adLyWa6z6j+Hqz4mtd9iwUhe54sWO1ypnaSKKEbb/lfooC+6wFRLQauJXXe5nC1VKXwotDY2y1aZVlvlY3hvgOwwM8dIE+k4AmPS/
::VxJWYpytWfLkKkoxnq0tBYsteV0BmPsa/3ApmMP6Jkz3bohOaPNLeLcZYHi+5wTEgxPs7XVaIytFbMm8KjvK8yMzTJrCl/tv9yky5tke73qbKe98O7bD71tTe7+OUzdxXiB7qZ3T0/AUvmsEfbN+5rP1go4LbeWJGs+MTOZbCKrWLhJy4biQoqT23gs7vspvF5NzOdaS
::3r/FnnWqBrrIESpIdCwooPKGhmgnDearkrd6Ybd4PdEF54rHemWxc1N+S9kWObih16/ebjOdLsMGk9ONyUe6dNjk8dEGn48xE25IL6Up/T12fpeycth9yo+uPsZiOZahHAyZcactDIylwMbZgWCX2e8OkTwzw0Toh4EBsECXQ8kwp/kQcMr6DEHDR2/KTUV150bzOHhr
::ocmJ9tsOnUCit6pDPmmJpZvFNmhTwEcul5JLB9fCB38sH+DC7LLfiqms78/Vd7J57SVkF9pDw1J4vPT20GBarTkyiutuswtz81o6f3KYQHqHF5Bp7q1WzGbO5RhpzjD/+CnvgNGH+HXwaIZQ4sWaTw2HlCmPZ68AsNr62G1YIUhN4g8B/aJWRo/90Yc/iwAqT+BLuaJO
::Tf8HGPEn+BAmMDz7VU+wOGFdvL/uLBkBGd9OxVi+L+2Qj0sT8OqEIujxJTS6yNV03ei3WJZkvoPbYUVqCEL71EvTO463uLXSJdItnicjjAoEj/fLa1lKo4bwmR8A9j8PQdOJK/1i7oO6uv47TNpRFLWKgVT78p54vwvSR1NuLM49hxNtpsLVGl3cVDqeg/WJY/wE5fo7
::uXnbZPRARjuDftznd9OFNoMb9TpVfQX1y5p4WsxkAVzWslMpLCA06NUEy5nG4p5kX04rh7yA7ulqjx/CrKXFfKvRbQfHsVSF5w2RoTJxue6lra3J5vl19ASCpX81sEl8PeOGJvo0XB71BlV1xsiwefc5Xu8hn//3NGxhsZdQAunDaB1CBdRvQiu5pDNPWZ3X2vfELFxe
::ELR8Xf/1a7GUuLH4LcDdxh4lxOtXjCjJ4l40/veDm9zW8XHTC79X6C8+LndlvUdoPuqfNOZD9jX/e6lTMzugJaLuY+7N40/rdPnz1r8AUEsDBBQAAAAIAAAoIVRoKRnlcwsAALcjAAAiAAAAZmlsZXMvcHJvamVjdC9sYXVuY2hlci9zcmMvSGVyby5jc61aS28byRG+
::61e0CexiZj0akxSl9VqrNWTJtI2VbEGSYy+CHEZkkxxoOD07Dz3iFRDknMMim0OQQxLsOYcA+SPcf5SvqnsenBla9CYCRHH6WfVV1VfVPXr0SByrMPVCTxx5WTiayVhsipmaS4Gv6olIUi/1R+LaC4LIi2TsiIkfy0ngy0R44VikMykmgZeKaaCu/XAqTgLvVlxkaapC
::dyNLqOnsNknlfHfpyT30vWmoEiye1Htij1Zqb83/9g9r/e/8cKyuE3eo4nmx4rtzfw6N9loHudy5u7ERenOZRN5I5ljkUGx82BD4GQVekoiXwOPEC2UgnojhDXfobvqJsosAMMXSG6swuBVnIxlK87knQnmtv1v27sopwwLXIX/qaUVry9QLpQKxH/pzL5VjjE/jTDrl
::jDdh0XYGK2bJ8zhWMOCzLLltrJWkMQF27qcBSdxZ/HXx0+Kfix8XPy/+1cEC2QW1dvKl+KGxyFjhrxQnsZrGMqFBm73GIHklw1Tsj1JfhewtB2i9LIcVgBjjpcaEhIZuqkJRIp6q6NpLRzOYS40uyeZ5iwuZ4/S1vG6d+AKOSyCKCLIMb8xOeWt1iomF0mLwFtaAv+yJ
::85mcS/dMzn2rtz2xNdItfV2Xe4Fps/Mr6iu3HKkwSRFgChF26o19Rn677Nc98M/UEX6Yxgrd3bKbPWSm0Am3D0lUxO/Nsbri+MpHYaKYRLTyVrdhrsLtLbvoKv2efs69C4LaONsuTDuC8X14wmsElnGm//zyh8W/f/njL3/qVAecKva25Qb3JEtmz5hBdpc2Yk9wX4Wp
::jK+8gMTd2jWN53Ah8XBPWIkjpC32vhHDGJtXrXdX1+xK+WNxJtNhlFgMVDJXKp3Z4oNBQz+Lp2Kni5gHNpU1TuUITDEN5FBoUakBM6eSPmOZZnHIjlQOtLb6DuD0p7MUHNvrDhxx7KUz99gPrf5ON3/ybqxeH0/v/DE2x8Ctvg1v2e7b2L9NAiNAcujH6W1dhGKUeyD9
::AGa3SoEAJVG3tEoNHNEb0K9d24zxGQa3xBG1HQoC+vzzKve0zNd+V5+f+6P44Qfjwl+LXsvssxlcuJh85cViAhaHmYYgdSJ0GDtf8zc+exOJxIMeIKizIMif3Vq/yQtEbZLG0mqVJrKQP/d/L8fLYlX96G00xkiNBYhtZbCwKtceh73WCDJYRBSkf4mExtpeDgB/Iiye
::izkPtOM/Dz0oMraZA7CmxYxgMwe6zwMvSuTYPVepF5xJkMk4WV7x0SPBVMZpvEhAgZykRXYP8rrAD/n5whtdTmOVheMnorfNoeInQoYqm86WpYWgMSG6Jx6wgiS10ZB8hYCnNHAlh2xIY6OntOoTWrepfI0BYKpet9sVj3gfu0kQld42KjHgYSCh2koVsUoRFhijrmQc
::+2Opzf0mNC50MEMsybH1nLLafjxNiH4+AKREuo1BEh7acJQqq/DahrlWOJBm/FBdr2Ns8D45RUEzXbc3cXjyJjsMNjd+g7Ym3A/YQ0mfFql1qFWlL/ybw/g0C0My9V4lquv+wfmqIJCnpaC9PJ09JA0eia47QF6EW9TWMOGUGLfaa8luDNpNMUBneZQEMrLG4DtkR3ZM
::8tAyTRZNLRFoQlOXaflCLeOqKNjiVQiX9AlFqzZWBolcalg2eBn4SUkPVdJkMavrV/NBba+6DpVZWp22ScsWbrrCJ8XNqUzApEvxsooqdQyZCbImlI6DceRTmO+yUq+SlyAthBsqtJQ4UR8CLMoVZHrd/iL2ohlOHZZtm+k4VET+e3jZVzuT5U24aHeNBGf4gN9rnI68
::W5Wl3ObQMuhot/A6mByrLJEwqLT42xrYaCHKedI9UiO2h90SIDMoWeZ494BOOX6YrJ5FaM6IXhEdFP4UJHjYFQdZnKi4yujU9dS0Jy4ZAFGaPx7KiZcF6a74FvXZMtVVLFxR49cAdyS9K1kn4ApAuh+bay2KEAdZeAi9ilIrxa4KqpeTS8rcI+EhtlzbtIS9dLW5KCny
::PBPS7hEys30PWVQUrJJbOxHkg+2cGE8yYGK10IbB4iPMUEWJVf5V5nwbNaGCQZtmazMOJi9bBgWOH0ZZKkY6Bz8RcabrGH1MzMLUD3RdoxGnQx5KoESmOAkvJ2a9IR0PynSijzwfTer36MvH3/+fd+QxmZudvhSn7LwQtsumukmraOoBa1uRueZV8orw/lbeWvhNxKW8
::PfRSzy4LftNC0tMI94yvXpDI6h3PqZCjDpapsnC+5nooYwZ7I/7WfIrABJroOFAY39i32cWy2veB+6EeTIWvVmHH8jpfjQs/usvhz2Vel2ZeqHSoRllSp8GlnJQvXgxed/UjlXzC8uXo9dY/9JNIASZ2nzE/UG3ykQAoB0EGXcrni2BHnbQrDXllUzS00FbeWy79adR1
::goSaWvy5ZhTr8/3XYps8zVwL4MnOC+ulCXkJI928fAHp+O7L7y0IigLmIJBebD3D0exABSq2m7Njup/Yq19J0FWUI/RnceHAT+VFxfKNVFl70R3bczY5CiEudm1HBP6Ej6E9zLy0xRc4gu3ek69IugQ5dcyl2JlJ1vgmU4RKZJHkpVlj79qatlW1OG0Sd3DdbVv97W1s
::ftkykLYzXF+tipoDtZbXKh4fyIBOkxqgb8SXO12UPI9R5+x8bNZ3mGIuwr8DGv3H+Djxb2TgamytfGkbpxzC7aOleqOvCWRZGO6TV1p6c6ftGkrLtym2uo6R6Vh6SRZLq3P85vX5/uv9jlOobjur5d7q2i0Yl5JoezmtlrhrtNCtq3vgRZxEp3xFivPs2yiSMVFN7OOY
::bpVXpw7FwH4QzTyL3d59N/NT1OPaBXpfduECfKQ8pesK6xKPOzbq/B26UKujMlhGJY+GnceO6D1uU1JjkivYgtsq8ZC5VhulsvNgFe6EAN/X7wf+NJyDbtzXiH/I2OrtkS6bLlquVAvQNX9Bj4gviXX+cszrA/0JIPQVdAsW5vVB4F3IgMMKufGp6Cz+sfj74i+Ln/D5
::M37/vPjb4scOvMYqXhF8sycomDqCm9luRR+RR5ecrPNZB8HWcV23Q3cA/JKiPbBZgNNWqjOh+B7r9YFsHpnFtxz2weOiSeO+4gjNx+41o9KQAoQqlPua9V7a+wsQ8dYECtZazTVPcT3cdZYuSvIlVwWi3vxm5eaEiHXvVRJZA7z3mbBq0vUgM47Sm1CvkPx9uyRMvV7c
::tM1N1R7X9+PfxhVs+vKdiyOWYq5wDHu1aFz6V5NQ68jKpUIy8yKawKIwx8ixpQPIRIpdyWM8msSaX/ghzrtjqa8qk9VSlZMB26dNrYg58Tl98VtIhXLtWZwlM0NJw1jNUatcWP2tbUcga5YfNks/xOTCUhYt5ZAN/zejPAtQqdxvlCldvaQKWYlNs1YKadymrY5Kxmaa
::2++IhLE01VUjTucOU9C/pLoPTj+gNDJAVcInzAmQTVIZJU+E9OgNJJTMYroW98QIDShtRhqTTwEtf7PoQMj7sYIY5n0V031KuZJeDqVKzPm1KJ1xkT79TVTsqNo+LpLmjPSmLGFOTTk46IIuBoCgighSxG212nm4HMHAqn+vl140XXQyLVzwRAW3U8BzwZnzt79D4U+D
::TxRSxtBKb1iCTfHYZNaiHaL0tqiz3sETHmKCuFvLr7gUo1ONftNFN+P8eJDJxL5Pt0iGRrsTGdYjD3VKI/Kg3qGXzM7SW35BWnx3D3G0v7t3v1HWoKWW136aqTYH9GvnlEWVKqNOhc0JAsCC8A6tuCIP6n8IcI9kOOXqGBl7iILkXN5wPaG7HW47m3tEH5X/RkAW0i+/
::TyXfG9Y4qUvImI/2kq04pgxqNVu/b3P9xTdmTckr1EJHj5YR65pv0G3lTYKv5E3GkA4y7nvz9zvzl2U231vz3V3tHHq3cbfxX1BLAwQUAAAACAAAKCFUB15SWfALAAC7JQAAJQAAAGZpbGVzL3Byb2plY3QvbGF1bmNoZXIvc3JjL1Zpc3VhbHMuY3PtGl1z2zby3b8C
::1cy1ZE3TkmKnSZRMxnHixHNx4rOaczqZPkAkJDGmAJaALOtc//fbXYAUxQ87zfXxFEcEF8DuYrGfgPb32ZmShkvO3vOljOYiZ3vsOtFLnupn7FrkOlGSrXiaZjyDTh0JKQLGr7nhuQ5YqmaKeWYuGExVbJWYOcO385Sv2WRpDMxONEskewf9YaT9cGepEzlj47U2YjHa
::eguPVZqKyABNHb4FSnkS1Ua8TvhMKm2SSNd7cr6C13Zo8Ry+7ug/XfBZc/ZlImO10uGJyhclvctfkwWI4kXroJA6Rzs7ki+EzngkCgkXAt653WHw0YbDIliUcq3ZG64FQW0ffrLlJIV+N2yaKm7Yx6XxbMv47JYZ4OGMm3l4xm+8fuDaifQGAQzwRywXZplLNoA99fAL
::Zv3cbI3Y3b1UT+V30jXsOeuHh1P2kh0AOVP+f2ZZIpQ+zT5XK29vSJ27bBiwRz7bZ8OCs7udpsiOSAXvFdq1SmKGG+y9zXk2B5Vhs4AdRZFaSsN4wC5A17icpeKE5YFbbc5jv8S3wYwfu/3eNc9ZBiL4lIQXgCn28ooIYHrADnzf35q5jQc/qG+CJYsZIOLsxQsml2kK
::gqLHM7AWHqMJGI/7o8bkZMo8nPqDneY3BjTp4QcZ17h5s3DMr4XXghk/0CvMcZpkXtY54lQakWcq5WirZyoWgLUBCz8IngttPohkNp+ovAvZeXIj0o/TqRbGoapBwnc8nXbNxg0maaJIApZ38nwBrKhceNq0DLlrQETqbPJhwVYUYwLcS7FiY5Um8at8qeceODWVh5fz
::xAjfBz5OkjQ9B33xJgHrkrA2OaKM5lvq8eefriM81R8A8DF/s8jM2uPhB/A2PqhP72UPtMe+h+PlxA5HIx344a/qUwZO/FQCowmXpksBSPokVw8EGs2DjbWDhVfN9iRVKvfy8B3usAGTHQx9P2B2xa9SHl0FaFlj4uIoTWZyIaQJjwWqyoO7sHnbcgP7+5ZD1jvrUQAK
::mEZpsxWKuOkp3sOQmp9w/TlYmZLp2kn1y+/sDOR9y3qfQ/x87gXQxPZn2wzpn22Gn8OySWPZ3eheN3qZxLDntj1HN+q85BzEBj7yZ/bLtNsTt7syi+ymaKyLBqEv9g+6oWNe7IrVw7+NkkPLIvzucpx2bFQNGzVFso7UisKvKcYNzGuOvYE1rFt71rX5aJYqja3fWyhl
::5rDX6FZGdQDG9Op7+EFJMdr5dlO3Umj64ylIyEsg6CQwpz+Cx3N2CI/dXb/VAsvxX+34rzD+F3h0jS+CwtmX5PcvX39Hh/HT558KZ1OGOfQ4NxBgv4K2RaAW0ExsE/9qYmvKBoQ46jTJ0whSvSux1sQ8vmlyIcwjY/10apO/hnW+TdfZXLfHcURiCl/4Ti2Qid4cnmB3
::wJPGV0g0IUsFwFsINgiYwRNeT4BbytJ6U2oB6JO2gKWm16MYdaLH47gXbK38OFWaSEXYQFqQv8LrIpH4wm/ohd/Ayz8F6mAP1g0vx3MRXdE8bADgtUiFIUwxtXqYckwhJKJb7+W2WSM+BvbJ7fc0tRCNWhF9yDKRgQvytYgAG7jyVE2IygwbCOBWVDNOojrn2nKRYYMQ
::RhZfVCNOWoxdCQZUGDkWMra8SJAS+7ctCLYFT7k+Yodnb1RTi8uidIByAoyJYREB4hRRzqemLDCwZEiLAkQvs0zlBqqLLF1qxiVTGaYUPGXREkL4ghF3Lbp0lJuVyq9qygRcvFlMRByLmE2wKknSeK+gFmZ6wDhQyc0+FAIQlsKv2WzEpFoRVwslVTTPUfdAryGDqBRD
::qOiDcDgID8IOZ1oGGJvuXRIBkNV7xWOvt02zV7G/rvgEEcptASyVQhU4IADesuPpLDyLXCdEpRpudlcNTw69ZcrKtCt2oRO6EFARAtquMROlUvaO62O7O7dsJswmvrk9c7nqCDnpwGP5GQssAUXsEVq7Br+B7uVLJ81qJIOdfgW7a/aSas2qppBCFZrmufmbbihPpYJy
::IMvSBDTEqHJsxPO48Fld3ELR54TuOT/lZnfGQtAiDgZOIeQaK+PNjvrkxK+/9MmDF4iKlV9/GRC8sbeFKCDzI8XCgX5FQlv0HbJ6173pANYDJDa7J0LySSo6yyQrGCluUENpz3fqcarAwEy+fqBQclLNIL5vSu7TjyFm0OGxWkzAmXio/RcQrEDxy40NM7llU1X6GzQQ
::H0X45ibRRntIw2c//mij+taQUzlVtj98L+QMeHn+gg0ev4foOegPD9yjGZwr6QIsRPDF1hqI+MdMyAswdIver04hP4eVFfm7E/BCY0LiWVwticatqw1xPCWcyOdB/+ljXJYFu1zdwf1yo2DNrxKz4JmdvpUikoaAPRhQ3NsaHAlaHK5KAUrOyByk0OARGqi0KQWUFZCS
::iBiKFVKxXJBfxh50u3TO1JHFOYdVEqEVjEovtbs7Ip5wcFEg48zwdaIziOfVqueu3SWSFTnFw3OcbzgQqO8uxHl3khUeaS0Wk3SN5fybGxEtDRZDDuj5CD7jMplCcIESVS3zSLhtJtq1kwRaW0FtW77Owf4VBSpn3rf79/qGYwV+aqtWKI424Hv7iAWaXZIstbZa6+KE
::jRb3S9BGg/ularXUGzriqajWHBV8+6xiI8EW2v0tO/HbMK8A6xYyIgVFVgEvUVFHPa+unliQkHBOQHuwEZe3ZcV7bEUnYkFh3I7CHtZ6BF8BeSi9i434JBNjD1Za1R0jJZbnMJeqZob6YLA4p6yGy7XTnUa8xFQJ7HOOOSkEr0p+ZJTyvy0ROjJgW5OlERoPRxXt0ZXA
::pue3ZynVGeXQDl1CxV84j0bFKShAntx4LlVq+MwiheqHw6dPp0HzCX/sLqiMO3zyC/XXno1xg8EB9deedlw3H25MwAZ1jGUPdmIm1VLqcrf0mtxAsozTyV5FJIvNYS0f/QV7J/n/3+b/F5svhVQcIqOkAvYdVt9m9AEZlt9drl9uX+k8K/bYVnVk41ku9nKo+0QOabGS
::kS3edPIfMWKUwk5zrDPJrEFNjKbIHUEPFloUTKw7sMXZGOlAinpq4zAmgLVCzQYgNgG/NMtRKBv2x0DVki5BlfIgoKLOFAUB1iwEcPVgkRnATu0NGkUM4XEJdK10WRUVBtMERo21MMwsrnm6FFiZrIqyjiAjqkFitLe7tmLHHrAVuYjDulnzJmfZwCqpSwc+SBxAOB6J
::qeSLMgWEvCiZLRIxC24yXCInrA5+j/0insJc2ZDMlUCFuQKs3Vz/0qK3ZlZmbWWtG1aCKg+BPSzGyzluQvt4NJxk2flRPpvAmiuqAwiLLe/QHwcJmyVxLR/Ee53CLCnxssa/Yf7BG6JZeJwKnnu/zsVChK9m/uib713ewcL/teRgk+tXSbSc4C1q22UQ+hwnxEriYcNL
::hzhbCqpCJpvIgLdsDlhW866Qt363BQv4JEwS0C2wVEzBlSewOg67PFEGMpCApaRSVyIzzB0Z0QFY68oIw4Mrg7KtHz4eTh9aYTXPn3MSOmJ+D6Unz2GX4wQSJ3sCXKOIfISfwWEPiDS9WtJ0zVklWxzQo7KganqDJ4dluG/29qt9/anfPOwlVi1Nv33/rWRb5VS1YpTS
::weG0UydowOHhFNY0+FulB3xYFsPfrAirDLgexwKI8wEZ1fqGgy3pPr1PhJZUbWn31Edtdyj3edGqS9ukQlXH9EPhmcqOum/6oemc/NKxf5PrrSQpnyQlMXFlnJPUfRlFgoUt01kipcifsYwu6Sapiq40y5dSYi+3RDnTfywhyWg5xB3b+d9xs3+uQEQneJfhrvKLRncK
::CpkCuvUno+KOSoDsK+njo7Zrqhxyr0d+S+q9sA75b7hmarswki0XRs2wEaslulDQX5iJtzv29xWn0BoC37Jpn+5ur/UuLQLntWtRHCvtAVb84Qj+SIgktU9Wt+6Y+lsxdZzI1qldvGRzThcwDqnnoYsZhI9hbgITPbtGHxT8HwAGpSSdtrOeY4Fgm7sv2OBed9R5WV96
::iYM+rAE3wkeHUfxmhtDjRffw8HDz5fvtF250/4prtt+dbqT90g11qml0dzv/BVBLAwQUAAAACAAAKCFUx7ccqdACAAAGBQAADQAAAG1hbmlmZXN0Lmpzb26VVLtuFDEU7fMV1lYgJdHY42c6GqCAEhqWwva9Fgub3Wh2AkhRpE0oQIIGiQKJT6BZCIEoTylf4PkFvoTr
::3QRFCgUpPON7fXzuw/bZWmK9dtAOsbfGevlLnnVv8kn3Nu930zWWT/M3Gges28knNPmeZ4wm+/mMjB9kHuSfhH6/zPLhHHBG/xk7/5o/571uSmS73Yfzo7L9tHwOuynR7+Ujojihzfv5mBX26ZybiMjudsl92O3Q/zQf95Ypv5fYTAbjUcnwQaXmro0G0+B18Twcj1o/
::8it32vXxZOMZNrjyaAN8i1dwdwdDnBRwmk/KwrpvXhAtOZ8ssYIbP8fY9vtDvzmKxNLvT5pYkFfWXg4mm344WSwtsaeFJ11QF5YtGgT37bMS69+U/f694fjVapxnQejxEAoYIDgXREqgTKxRc1XVPDgFHKTn3LsoK1tHUOCkrrSsjJA6xgAChEMlLthafN0SXdts4sIR
::xutkJ8r6wjHCVyWeUbWWyqAIlgdeC6xdRBtESDXy2iajQMakvDUgPBdCekpHA3II1gfuqXy2vfzfNd/HZnytZuF8gCQdVBUi+oSgnfKVq0OqUBoBJjkdg/Lem0oJzaWrnatMFA6ClummNfskQm2llU4Ebh2vrKuoWmsq653QRtsalEi1BYwJfEzWc6WNTFJgSNLesObH
::i9tyrWzqqwZnQEUulPYWkk3WJYVBRkPdNRaU06AxqRBRBxMDNxggJmeVF+qmZXOnUGtqo+OWKxm54apW3FoA7yT1XQpH4enswaBUkeqtjQoJlaxEqBZHfXHbR4ug8yeTP+VZPuo+dO/yPsu/yDjr3szf7QH7R08aDJuDIaxcetgtfXs1+Jb9nn4qQnPCSD1IdWjszHWH
::5t3HbpeRWlwRpaIXFKgoxl7ZlQ8IQjtm+TifFu0oGXTvVy/fp08tNgvlkH9jr6QB6cJwgJOSQW9p+w9QSwECFAMUAAAACAAAKCFU+upU39gIAADzGgAAIgAAAAAAAAAAAAAAgAEAAAAAZmlsZXMvcHJvamVjdC9sYXVuY2hlci9zcmMvR2xvdy5jc1BLAQIUAxQAAAAI
::AAAoIVRoKRnlcwsAALcjAAAiAAAAAAAAAAAAAACAARgJAABmaWxlcy9wcm9qZWN0L2xhdW5jaGVyL3NyYy9IZXJvLmNzUEsBAhQDFAAAAAgAACghVAdeUlnwCwAAuyUAACUAAAAAAAAAAAAAAIAByxQAAGZpbGVzL3Byb2plY3QvbGF1bmNoZXIvc3JjL1Zpc3VhbHMu
::Y3NQSwECFAMUAAAACAAAKCFUx7ccqdACAAAGBQAADQAAAAAAAAAAAAAAgAH+IAAAbWFuaWZlc3QuanNvblBLBQYAAAAABAAEAC4BAAD5IwAAAAA=
::PAYLOAD-END
#PSSTART
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
function Norm([byte[]]$b) {
  $s = 0; if ($b.Length -ge 3 -and $b[0] -eq 0xEF -and $b[1] -eq 0xBB -and $b[2] -eq 0xBF) { $s = 3 }
  $t = [Text.Encoding]::UTF8.GetString($b, $s, $b.Length - $s).Replace("`r`n", "`n")
  return ,[Text.Encoding]::UTF8.GetBytes($t)
}
function Sha([byte[]]$b) { $h = [Security.Cryptography.SHA256]::Create(); return -join ($h.ComputeHash($b) | ForEach-Object { $_.ToString('x2') }) }
function Cur($f) { $p = Join-Path $root $f.path; if (-not (Test-Path -LiteralPath $p)) { return $null }; $b = [IO.File]::ReadAllBytes($p); if ($f.text) { $b = Norm $b }; return Sha $b }
$bat = $env:MBAT; $root = Split-Path -Parent $bat
$text = [IO.File]::ReadAllText($bat)
$m = [regex]::Match($text, '(?s)::PAYLOAD-BEGIN\r?\n(.*?)::PAYLOAD-END')
$b64 = ($m.Groups[1].Value -split "`r?`n" | ForEach-Object { $_ -replace '^::', '' }) -join ''
Add-Type -AssemblyName System.IO.Compression
$zip = New-Object IO.Compression.ZipArchive((New-Object IO.MemoryStream(,[Convert]::FromBase64String($b64))), ([IO.Compression.ZipArchiveMode]::Read))
function Entry([string]$n) { $e = $zip.GetEntry($n); $ms = New-Object IO.MemoryStream; $s = $e.Open(); $s.CopyTo($ms); $s.Dispose(); return ,$ms.ToArray() }
$man = [Text.Encoding]::UTF8.GetString((Entry 'manifest.json')) | ConvertFrom-Json
$sep = [IO.Path]::DirectorySeparatorChar
foreach ($f in $man.files) { $f.path = $f.path.Replace('\', $sep) }
$man.markers = @($man.markers | ForEach-Object { $_.Replace('\', $sep) })
Write-Host ''
Write-Host ('  Montana: ' + $man.title) -ForegroundColor Cyan
Write-Host ('  Обновление ' + $man.version + ', файлов: ' + @($man.files).Count)
Write-Host ''
foreach ($marker in $man.markers) { if (-not (Test-Path (Join-Path $root $marker))) { Write-Host "Положите этот .bat в папку $($man.prefix), рядом с папкой project. Сейчас он лежит в: $root" -ForegroundColor Red; exit 2 } }
$bad = @(); $todo = @()
foreach ($f in $man.files) {
  $c = Cur $f
  if ($f.delete) { if ($c -eq $null) { continue }; if ($c -ne $f.old) { $bad += "$($f.path) (изменён вручную)" } else { $todo += $f }; continue }
  if ($c -eq $f.new) { continue }
  if ($f.old -eq $null) { if ($c -ne $null) { $bad += "$($f.path) (уже существует, другой)" } else { $todo += $f } }
  elseif ($c -eq $null) { $bad += "$($f.path) (нет файла)" }
  elseif ($c -ne $f.old) { $bad += "$($f.path) (изменён вручную)" }
  else { $todo += $f }
}
if ($bad.Count) {
  if ($man.after) { Write-Host ('Сначала запустите ' + $man.after + ' — обновления ставятся по порядку. Ничего не изменено.') -ForegroundColor Red; Write-Host 'Если он уже установлен, значит эти файлы изменены вручную:' }
  else { Write-Host 'Эти файлы отличаются от версии, под которую сделано обновление. Ничего не изменено:' -ForegroundColor Red }
  $bad | ForEach-Object { Write-Host "  - $_" }; Write-Host 'Пришлите скриншот этого окна.'; exit 2 }
if (-not $todo.Count) { Write-Host 'Это обновление уже установлено, менять нечего.' -ForegroundColor Green; exit 0 }
$bk = Join-Path (Join-Path $root '_montana-backup') ($man.version + '-' + (Get-Date -Format 'yyyyMMdd-HHmmss'))
$bkf = Join-Path $bk 'files'
New-Item -ItemType Directory -Force $bkf | Out-Null
$created = @()
foreach ($f in $todo) { $p = Join-Path $root $f.path; if (Test-Path -LiteralPath $p) { $d = Join-Path $bkf $f.path; New-Item -ItemType Directory -Force (Split-Path $d) | Out-Null; Copy-Item -LiteralPath $p $d -Force } else { $created += $f.path } }
$undo = @('@echo off', 'chcp 65001 >nul', ('xcopy /E /I /Y /Q "%~dp0files" "' + $root + '\" >nul'))
foreach ($c in $created) { $undo += ('del /f /q "' + (Join-Path $root $c) + '" 2>nul') }
$undo += 'echo Откат выполнен.'; $undo += 'pause'
[IO.File]::WriteAllLines((Join-Path $bk ('UNDO-' + $man.version + '.bat')), [string[]]$undo, (New-Object Text.UTF8Encoding($false)))
try {
  foreach ($f in $todo) {
    $p = Join-Path $root $f.path
    if ($f.delete) { Remove-Item -LiteralPath $p -Force; Write-Host "  удалён    $($f.path)"; continue }
    $data = Entry ('files/' + $f.path.Replace('\', '/'))
    if ($f.text) {
      $crlf = $true; $bom = [bool]$f.bom
      if (Test-Path -LiteralPath $p) { $o = [IO.File]::ReadAllBytes($p); $bom = $o.Length -ge 3 -and $o[0] -eq 0xEF -and $o[1] -eq 0xBB -and $o[2] -eq 0xBF; $ot = [Text.Encoding]::UTF8.GetString($o); $crlf = $ot.Contains("`r`n") -or -not $ot.Contains("`n") }
      $t = [Text.Encoding]::UTF8.GetString($data); if ($crlf) { $t = $t.Replace("`n", "`r`n") }
      $data = [Text.Encoding]::UTF8.GetBytes($t); if ($bom) { $data = [byte[]](0xEF,0xBB,0xBF) + $data }
    }
    New-Item -ItemType Directory -Force (Split-Path $p) | Out-Null
    [IO.File]::WriteAllBytes($p, $data)
    if ((Cur $f) -ne $f.new) { throw "проверка после записи не прошла: $($f.path)" }
    Write-Host "  обновлён  $($f.path)"
  }
} catch {
  Write-Host ('Ошибка: ' + $_.Exception.Message) -ForegroundColor Red
  Write-Host 'Возвращаю файлы из резервной копии...' -ForegroundColor Yellow
  if (Get-ChildItem $bkf) { Copy-Item -Recurse -Force (Join-Path $bkf '*') $root }
  foreach ($c in $created) { Remove-Item -LiteralPath (Join-Path $root $c) -Force -ErrorAction SilentlyContinue }
  Write-Host 'Всё возвращено как было.'; exit 1
}
Write-Host ''
Write-Host 'Готово.' -ForegroundColor Green
Write-Host ('Откатить: ' + $bk + '\UNDO-' + $man.version + '.bat')
foreach ($n in $man.next) { Write-Host $n -ForegroundColor Cyan }
exit 0
