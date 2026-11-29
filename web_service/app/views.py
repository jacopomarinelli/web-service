from django.shortcuts import render
from django.db import IntegrityError, OperationalError  #gestione errori DB
from rest_framework.decorators import api_view
from rest_framework.response import Response

from .serializers import ClienteSerializer, FatturaSerializer, LetturaSerializer, UtenzaSerializer
from .models import Cliente, Fattura, Lettura, Utenza  #AGGIUNTO modelli

# Create your views here.

def inserisci(request, serializer_class, model_class):
    try:
        
        pre_insert = model_class.objects.count()

        #Legge la lista JSON inviata dalla Servlet
        serializer = serializer_class(data=request.data, many=True)

        # Se i dati non rispettano la struttura prevista, restituisce errore 400
        if not serializer.is_valid():
            return Response({
                'codice_errore': 'DATI_NON_VALIDI',
                'dettagli': serializer.errors
            }, status=400)

        #Trasforma i dati in istanze del modello e le salva nel DB
        istanze = [model_class(**dato) for dato in serializer.validated_data]
        model_class.objects.bulk_create(istanze, ignore_conflicts=True)

        post_insert = model_class.objects.count()

        return Response({
            'righe_ricevute': len(istanze),
            'righe_nuove': post_insert - pre_insert,
            'righe_in_tabella': post_insert
        }, status=201)

    except IntegrityError:
        return Response({
            'codice_errore': 'VIOLAZIONE_VINCOLO',
            'dettagli': 'Dato duplicato o vincolo di unicità violato'
        }, status=409)

    except OperationalError:
        return Response({
            'codice_errore': 'DATABASE_NON_RAGGIUNGIBILE',
            'dettagli': 'Impossibile connettersi al database locale'
        }, status=503)

    except Exception as e:
        return Response({
            'codice_errore': 'ERRORE_IMPREVISTO',
            'dettagli': str(e)
        }, status=500)


@api_view(['POST'])
def inserisci_clienti(request):
    return inserisci(request, ClienteSerializer, Cliente)

@api_view(['POST'])
def inserisci_fatture(request):
    return inserisci(request, FatturaSerializer, Fattura)

@api_view(['POST'])
def inserisci_letture(request):
    return inserisci(request, LetturaSerializer, Lettura)

@api_view(['POST'])
def inserisci_utenze(request):
    return inserisci(request, UtenzaSerializer, Utenza)


@api_view(['GET'])
def ritorna_righe_presenti(request):
    return Response({
        'righe_in_clienti': Cliente.objects.count(),
        'righe_in_fatture': Fattura.objects.count(),
        'righe_in_utenze': Utenza.objects.count(),
        'righe_in_letture': Lettura.objects.count(),
    })