from rest_framework import serializers
from .models import Cliente, Fattura, Lettura, Utenza, codice_cliente_validator, codice_fiscale_validator, codice_numerico_validator, numero_fattura_validator

class ClienteSerializer(serializers.ModelSerializer):
    class Meta:
        model = Cliente         # riferimento al modello Cliente
        fields = '__all__'      # comprende tutti i campi del modello
        extra_kwargs = {
            'codice': {'validators': [codice_cliente_validator]},
            'codice_fiscale': {'validators': [codice_fiscale_validator]},
        }

class FatturaSerializer(serializers.ModelSerializer):
    class Meta:
        model = Fattura         # riferimento al modello Fattura
        fields = '__all__'      # comprende tutti i campi del modello
        extra_kwargs = {
            'numero': {'validators': [numero_fattura_validator]},
        }

class LetturaSerializer(serializers.ModelSerializer):
    # campo utenza serializzato come semplice stringa
    utenza = serializers.CharField(source='utenza_id', max_length=8, validators=[codice_numerico_validator])
    # campo fattura serializzato come semplice stringa
    fattura = serializers.CharField(source='fattura_id', max_length=13, allow_null=True, allow_blank=True, validators=[numero_fattura_validator])
    
    def validate_fattura(self, value):
        # "" -> None, così la FK resta NULL
        if value is None or value == "":
            return None
        return value
    
    class Meta:
        model = Lettura         # riferimento al modello Lettura
        fields = '__all__'      # comprende tutti i campi del modello
        validators = []         # lista vuota comporta che non vengono fatti controlli di unicità

class UtenzaSerializer(serializers.ModelSerializer):
    # campo cliente serializzato come semplice stringa
    cliente = serializers.CharField(source='cliente_id', max_length=6, validators=[codice_cliente_validator])
    
    class Meta:
        model = Utenza          # riferimento al modello Utenza
        fields = '__all__'      # comprende tutti i campi del modello
        extra_kwargs = {
            'codice': {'validators': [codice_numerico_validator]},
        }
