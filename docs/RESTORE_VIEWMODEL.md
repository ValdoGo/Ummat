# Restaurar IslamicViewModel.kt

O ficheiro `IslamicViewModel.kt` no main ficou corrompido num push.
Restaura a versão boa e aplica o default adhan1:

```bash
cd /caminho/para/Ummat
git fetch origin
git checkout eea1cce32dfb7602225b8d6142b9858258452f00 -- app/src/main/java/com/example/ui/IslamicViewModel.kt

# Default offline adhan1 (em vez de adhan_mecca)
sed -i 's/adhan_mecca/adhan1/g' app/src/main/java/com/example/ui/IslamicViewModel.kt

git add app/src/main/java/com/example/ui/IslamicViewModel.kt
git commit -m "fix: restore ViewModel + default adhan1 offline"
git push
```

Em Ajustes, a lista já vem de `AdhanAudioData.options` → **Adhan 1 … Adhan 13**.
A escolha grava `adhan_sound` e o `AdhanService` toca o asset correspondente na hora da salah.
